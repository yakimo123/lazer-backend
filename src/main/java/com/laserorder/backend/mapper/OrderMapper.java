package com.laserorder.backend.mapper;

import com.laserorder.backend.dto.response.EngravingParameterResponse;
import com.laserorder.backend.dto.response.OrderResponse;
import com.laserorder.backend.dto.response.UserResponse;
import com.laserorder.backend.entity.EngravingParameter;
import com.laserorder.backend.entity.Image;
import com.laserorder.backend.entity.Order;
import com.laserorder.backend.entity.User;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

import java.util.Set;

@Mapper(componentModel = "spring")
public interface OrderMapper {

    @Mapping(target = "user", source = "user", qualifiedByName = "mapUser")
    @Mapping(target = "guestName", source = "customerName")
    @Mapping(target = "guestPhone", source = "customerPhone")
    @Mapping(target = "imagePath", source = "images", qualifiedByName = "mapFirstImagePath")
    @Mapping(target = "engravingParameter", source = "engravingParameter", qualifiedByName = "mapEngravingParameter")
    OrderResponse toResponse(Order order);

    @Named("mapUser")
    default UserResponse mapUser(User user) {
        if (user == null) return null;
        return UserResponse.builder()
            .id(user.getId())
            .email(user.getEmail())
            .balance(user.getBalance())
            .role(user.getRole())
            .createdAt(user.getCreatedAt())
            .build();
    }

    @Named("mapFirstImagePath")
    default String mapFirstImagePath(Set<Image> images) {
        if (images == null || images.isEmpty()) return null;
        return images.iterator().next().getFilePath();
    }

    @Named("mapEngravingParameter")
    default EngravingParameterResponse mapEngravingParameter(EngravingParameter param) {
        if (param == null) return null;
        return EngravingParameterResponse.builder()
            .power(param.getPower())
            .speed(param.getSpeed())
            .dpi(param.getDpi())
            .passes(param.getPasses())
            .mode(param.getMode())
            .build();
    }
}
