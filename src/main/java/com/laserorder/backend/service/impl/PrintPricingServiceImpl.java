package com.laserorder.backend.service.impl;

import com.laserorder.backend.dto.request.CreatePrintPricingRequest;
import com.laserorder.backend.dto.response.PrintPricingResponse;
import com.laserorder.backend.entity.PrintPricing;
import com.laserorder.backend.mapper.PrintPricingMapper;
import com.laserorder.backend.repository.LaserMachineRepository;
import com.laserorder.backend.repository.MaterialRepository;
import com.laserorder.backend.repository.PrintPricingRepository;
import com.laserorder.backend.service.PrintPricingService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.laserorder.backend.dto.request.UpdatePrintPricingRequest;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
class PrintPricingServiceImpl implements PrintPricingService {

    private final PrintPricingRepository printPricingRepository;
    private final MaterialRepository materialRepository;
    private final LaserMachineRepository laserMachineRepository;
    private final PrintPricingMapper printPricingMapper;

    @Override
    @Transactional
    public PrintPricingResponse createPrintPricing(CreatePrintPricingRequest request) {
        log.info("Creating print pricing...");

        if (!materialRepository.existsById(request.getMaterialId())) {
            throw new RuntimeException("Material not found: " + request.getMaterialId());
        }
        if (!laserMachineRepository.existsById(request.getLaserMachineId())) {
            throw new RuntimeException("LaserMachine not found: " + request.getLaserMachineId());
        }

        PrintPricing pricing = printPricingMapper.toEntity(request);
        pricing.setMaterial(materialRepository.getReferenceById(request.getMaterialId()));
        pricing.setLaserMachine(laserMachineRepository.getReferenceById(request.getLaserMachineId()));

        PrintPricing saved = printPricingRepository.save(pricing);
        return printPricingMapper.toResponse(saved);
    }

    @Override
    public List<PrintPricingResponse> getAllPrintPricing() {
        return printPricingRepository.findAll().stream()
            .map(printPricingMapper::toResponse)
            .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public PrintPricingResponse updatePrintPricing(Long id, UpdatePrintPricingRequest request) {
        log.info("Updating print pricing id={}", id);

        PrintPricing pricing = printPricingRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("PrintPricing not found: " + id));

        if (!materialRepository.existsById(request.getMaterialId())) {
            throw new RuntimeException("Material not found: " + request.getMaterialId());
        }
        if (!laserMachineRepository.existsById(request.getLaserMachineId())) {
            throw new RuntimeException("LaserMachine not found: " + request.getLaserMachineId());
        }

        pricing.setMaterial(materialRepository.getReferenceById(request.getMaterialId()));
        pricing.setLaserMachine(laserMachineRepository.getReferenceById(request.getLaserMachineId()));
        pricing.setSize(request.getSize());
        pricing.setBasePrice(request.getBasePrice());

        PrintPricing saved = printPricingRepository.save(pricing);
        return printPricingMapper.toResponse(saved);
    }

    @Override
    @Transactional
    public void deletePrintPricing(Long id) {
        log.info("Deleting print pricing id={}", id);
        if (!printPricingRepository.existsById(id)) {
            throw new RuntimeException("PrintPricing not found: " + id);
        }
        printPricingRepository.deleteById(id);
    }
}
