package com.laserorder.backend.service.impl;

import com.laserorder.backend.dto.request.CreateOrderRequest;
import com.laserorder.backend.dto.request.UpdateEngravingParameterRequest;
import com.laserorder.backend.dto.response.OrderResponse;

import com.laserorder.backend.entity.EngravingParameter;
import com.laserorder.backend.entity.Image;
import com.laserorder.backend.entity.Material;
import com.laserorder.backend.entity.Order;
import com.laserorder.backend.entity.PrintPricing;
import com.laserorder.backend.mapper.OrderMapper;
import com.laserorder.backend.repository.*;
import com.laserorder.backend.service.OrderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
class OrderServiceImpl implements OrderService {

    private final OrderRepository orderRepository;
    private final UserRepository userRepository;
    private final ImageRepository imageRepository;
    private final PrintPricingRepository printPricingRepository;
    private final EngravingParameterRepository engravingParameterRepository;
    private final OrderMapper orderMapper;
    private final ApplicationEventPublisher applicationEventPublisher;

    @Override
    @Transactional
    public OrderResponse createOrder(CreateOrderRequest request) {
        log.info("Creating order with printPricingId={}, imageId={}", request.getPrintPricingId(), request.getImageId());

        // Validate user if provided (logged-in user, not guest)
        if (request.getUserId() != null && !userRepository.existsById(request.getUserId())) {
            throw new RuntimeException("User not found: " + request.getUserId());
        }

        // Resolve pricing rule — determines material, machine, size, and price
        PrintPricing pricing = printPricingRepository.findById(request.getPrintPricingId())
            .orElseThrow(() -> new RuntimeException("PrintPricing not found: " + request.getPrintPricingId()));

        // Validate that the single image exists
        Image image = imageRepository.findById(request.getImageId())
            .orElseThrow(() -> new RuntimeException("Image not found: " + request.getImageId()));

        // Determine order size: use requested size if provided, else calculate proportionally
        String finalSize;
        if (request.getSize() != null && !request.getSize().isBlank()) {
            finalSize = request.getSize();
            validateSize(finalSize, pricing.getSize());
        } else {
            finalSize = calculateProportionalSize(image.getFilePath(), pricing.getSize());
        }

        // Build and save order
        Order order = Order.builder()
            .customerName(request.getCustomerName())
            .customerPhone(request.getCustomerPhone())
            .shippingAddress(request.getShippingAddress())
            .material(pricing.getMaterial())
            .laserMachine(pricing.getLaserMachine())
            .size(finalSize)
            .images(Set.of(image))
            .totalAmount(pricing.getBasePrice())
            .status("PENDING")
            .build();

        if (request.getUserId() != null) {
            order.setUser(userRepository.getReferenceById(request.getUserId()));
        }

        Order savedOrder = orderRepository.save(order);
        log.info("Order {} created with status PENDING, totalAmount={}. Awaiting admin approval.", savedOrder.getId(), pricing.getBasePrice());


        // Tự động tạo EngravingParameter từ template của Material
        Material material = pricing.getMaterial();
        if (material.getDefaultPower() != null) {
            EngravingParameter params = EngravingParameter.builder()
                .order(savedOrder)
                .power(material.getDefaultPower())
                .speed(material.getDefaultSpeed())
                .dpi(material.getDefaultDpi())
                .passes(material.getDefaultPasses())
                .mode(material.getDefaultMode())
                .build();
            engravingParameterRepository.save(params);
            savedOrder.setEngravingParameter(params);
            log.info("EngravingParameter auto-created from Material template for order {}", savedOrder.getId());
        } else {
            log.warn("Material '{}' has no default engraving template. EngravingParameter not created for order {}.",
                material.getName(), savedOrder.getId());
        }

        return orderMapper.toResponse(savedOrder);
    }

    @Override
    public Page<OrderResponse> getAllOrders(String status, Pageable pageable) {
        if (status != null && !status.isBlank()) {
            return orderRepository.findByStatus(status, pageable)
                .map(orderMapper::toResponse);
        }
        return orderRepository.findAll(pageable)
            .map(orderMapper::toResponse);
    }

    @Override
    public List<OrderResponse> getOrdersByUserId(Long userId) {
        return orderRepository.findByUserId(userId).stream()
            .map(orderMapper::toResponse)
            .collect(Collectors.toList());
    }

    @Override
    public List<OrderResponse> getOrdersByCustomerPhone(String customerPhone) {
        return orderRepository.findByCustomerPhone(customerPhone).stream()
            .map(orderMapper::toResponse)
            .collect(Collectors.toList());
    }

    @Override
    public OrderResponse getOrderById(Long id) {
        return orderRepository.findById(id)
            .map(orderMapper::toResponse)
            .orElseThrow(() -> new RuntimeException("Order not found: " + id));
    }

    @Override
    @Transactional
    public OrderResponse approveOrder(Long id) {
        log.info("Approving order {}", id);
        Order order = orderRepository.findById(id)
            .orElseThrow(() -> new RuntimeException("Order not found: " + id));

        if (!"PENDING".equals(order.getStatus())) {
            throw new RuntimeException("Only PENDING orders can be approved. Current status: " + order.getStatus());
        }

        order.setStatus("PROCESSING_IMAGE");
        order.setRejectionReason(null);
        Order savedOrder = orderRepository.save(order);

        // Trigger async image → G-code processing now that admin has approved
        applicationEventPublisher.publishEvent(
            new com.laserorder.backend.event.OrderCreatedEvent(this, savedOrder.getId())
        );

        return orderMapper.toResponse(savedOrder);
    }

    @Override
    @Transactional
    public OrderResponse rejectOrder(Long id, String reason) {
        log.info("Rejecting order {} with reason: {}", id, reason);
        Order order = orderRepository.findById(id)
            .orElseThrow(() -> new RuntimeException("Order not found: " + id));

        if (!"PENDING".equals(order.getStatus())) {
            throw new RuntimeException("Only PENDING orders can be rejected. Current status: " + order.getStatus());
        }

        order.setStatus("REJECTED");
        order.setRejectionReason(reason);
        Order savedOrder = orderRepository.save(order);

        return orderMapper.toResponse(savedOrder);
    }

    private void validateSize(String requestedSize, String pricingSize) {
        try {
            String[] reqParts = requestedSize.toLowerCase().split("x");
            double reqW = Double.parseDouble(reqParts[0].trim());
            double reqH = Double.parseDouble(reqParts[1].trim());

            String[] priceParts = pricingSize.toLowerCase().split("x");
            double maxW = Double.parseDouble(priceParts[0].trim());
            double maxH = Double.parseDouble(priceParts[1].trim());

            // Cho phép xoay dọc/ngang miễn là khớp khung tối đa
            boolean fitsNormal = reqW <= maxW && reqH <= maxH;
            boolean fitsRotated = reqW <= maxH && reqH <= maxW;

            if (!fitsNormal && !fitsRotated) {
                throw new RuntimeException(String.format("Requested size %s exceeds maximum allowed print pricing size %s.", requestedSize, pricingSize));
            }
        } catch (NumberFormatException | ArrayIndexOutOfBoundsException e) {
            throw new RuntimeException("Invalid size format. Expected format: WidthxHeight (e.g., 100x60).");
        }
    }

    private String calculateProportionalSize(String imageUrl, String pricingSize) {
        try (java.io.InputStream in = java.net.URI.create(imageUrl).toURL().openStream();
             javax.imageio.stream.ImageInputStream iis = javax.imageio.ImageIO.createImageInputStream(in)) {

            java.util.Iterator<javax.imageio.ImageReader> readers = javax.imageio.ImageIO.getImageReaders(iis);
            if (readers.hasNext()) {
                javax.imageio.ImageReader reader = readers.next();
                try {
                    reader.setInput(iis, true);
                    int origWidth = reader.getWidth(0);
                    int origHeight = reader.getHeight(0);

                    String[] dimParts = pricingSize.toLowerCase().split("x");
                    double maxW = Double.parseDouble(dimParts[0].trim());
                    double maxH = Double.parseDouble(dimParts[1].trim());

                    double scaleW = maxW / origWidth;
                    double scaleH = maxH / origHeight;
                    double scale = Math.min(scaleW, scaleH);

                    double finalW = origWidth * scale;
                    double finalH = origHeight * scale;

                    log.info("Image original: {}x{} px", origWidth, origHeight);
                    log.info("Pricing max: {}x{} mm", maxW, maxH);
                    log.info("Scale chosen: {}, final size: {}x{} mm", scale, finalW, finalH);

                    return String.format(java.util.Locale.US, "%.1fx%.1f", finalW, finalH);
                } finally {
                    reader.dispose();
                }
            }
        } catch (Exception e) {
            log.warn("Failed to read image dimensions for URL {}: {}. Falling back to pricing size.", imageUrl, e.getMessage());
        }
        return pricingSize;
    }

    @Override
    @Transactional
    public OrderResponse updateEngravingParameters(Long orderId, UpdateEngravingParameterRequest request) {
        log.info("Updating engraving parameters for order {}", orderId);

        Order order = orderRepository.findById(orderId)
            .orElseThrow(() -> new RuntimeException("Order not found: " + orderId));

        EngravingParameter params = engravingParameterRepository.findByOrderId(orderId)
            .orElseGet(() -> EngravingParameter.builder().order(order).build());

        params.setPower(request.getPower());
        params.setSpeed(request.getSpeed());
        params.setDpi(request.getDpi());
        params.setPasses(request.getPasses());
        params.setMode(request.getMode());

        EngravingParameter saved = engravingParameterRepository.save(params);
        order.setEngravingParameter(saved);

        log.info("EngravingParameter updated for order {}: power={}, speed={}, dpi={}, passes={}, mode={}",
            orderId, request.getPower(), request.getSpeed(), request.getDpi(), request.getPasses(), request.getMode());

        return orderMapper.toResponse(order);
    }

    @Override
    @Transactional
    public OrderResponse reprocessOrder(Long id) {
        log.info("Reprocessing order {}", id);
        Order order = orderRepository.findById(id)
            .orElseThrow(() -> new RuntimeException("Order not found: " + id));

        if ("PENDING".equals(order.getStatus()) || "REJECTED".equals(order.getStatus())) {
            throw new RuntimeException(
                "Không thể xử lý lại đơn hàng với trạng thái: " + order.getStatus() + ". Đơn hàng phải được duyệt (APPROVED) trước đó."
            );
        }

        order.setStatus("PROCESSING_IMAGE");
        Order savedOrder = orderRepository.save(order);
        // Trigger async image → G-code processing now that admin has reprocessOrder
        applicationEventPublisher.publishEvent(
                new com.laserorder.backend.event.OrderCreatedEvent(this, savedOrder.getId())
        );

        return orderMapper.toResponse(savedOrder);
    }
}
