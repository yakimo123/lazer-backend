package com.laserorder.backend.mapper;

import com.laserorder.backend.dto.response.OrderResponse;
import com.laserorder.backend.entity.Image;
import com.laserorder.backend.entity.Order;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

import java.util.Set;

@Mapper(componentModel = "spring")
public interface OrderMapper {

    @Mapping(target = "userId", source = "user.id")
    @Mapping(target = "materialName", source = "material.name")
    @Mapping(target = "laserMachineName", source = "laserMachine.name")
    @Mapping(target = "imagePath", source = "images", qualifiedByName = "mapFirstImagePath")
    OrderResponse toResponse(Order order);

    @Named("mapFirstImagePath")
    default String mapFirstImagePath(Set<Image> images) {
        if (images == null || images.isEmpty()) return null;
        return images.iterator().next().getFilePath();
    }
}
