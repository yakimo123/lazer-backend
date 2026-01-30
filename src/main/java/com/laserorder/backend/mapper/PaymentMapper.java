package com.laserorder.backend.mapper;

import com.laserorder.backend.dto.request.CreatePaymentRequest;
import com.laserorder.backend.dto.response.PaymentResponse;
import com.laserorder.backend.entity.Order;
import com.laserorder.backend.entity.Payment;
import com.laserorder.backend.entity.PaymentMethod;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

@Mapper(componentModel = "spring")
public interface PaymentMapper {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "order", source = "orderId", qualifiedByName = "mapOrder")
    @Mapping(target = "paymentMethod", source = "paymentMethodId", qualifiedByName = "mapMethod")
    @Mapping(target = "status", constant = "PENDING")
    @Mapping(target = "createdAt", ignore = true)
    Payment toEntity(CreatePaymentRequest request);

    @Mapping(target = "orderId", source = "order.id")
    @Mapping(target = "paymentMethodName", source = "paymentMethod.name")
    PaymentResponse toResponse(Payment payment);

    @Named("mapOrder")
    default Order mapOrder(Long id) {
        if (id == null) return null;
        return Order.builder().id(id).build();
    }
    @Named("mapMethod")
    default PaymentMethod mapMethod(Long id) {
        if (id == null) return null;
        return PaymentMethod.builder().id(id).build();
    }
}
