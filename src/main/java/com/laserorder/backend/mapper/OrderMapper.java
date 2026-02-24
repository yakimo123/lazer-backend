package com.laserorder.backend.mapper;

import com.laserorder.backend.dto.request.CreateOrderRequest;
import com.laserorder.backend.dto.request.EngravingParameterDTO;
import com.laserorder.backend.dto.response.OrderResponse;
import com.laserorder.backend.entity.EngravingParameter;
import com.laserorder.backend.entity.Order;
import com.laserorder.backend.entity.User;
import com.laserorder.backend.entity.Material;
import com.laserorder.backend.entity.Image;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Mapper(componentModel = "spring")
public interface OrderMapper {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "user", source = "userId", qualifiedByName = "mapUser")
    @Mapping(target = "material", source = "materialId", qualifiedByName = "mapMaterial")
    @Mapping(target = "laserMachine", source = "laserMachineId", qualifiedByName = "mapLaserMachine")
    @Mapping(target = "images", source = "imageIds", qualifiedByName = "mapImages")
    @Mapping(target = "status", constant = "PENDING")
    @Mapping(target = "totalCost", constant = "0.0") // Overridden in service
    @Mapping(target = "createdAt", ignore = true)
    Order toEntity(CreateOrderRequest request);

    @Mapping(target = "userId", source = "user.id")
    @Mapping(target = "materialName", source = "material.name")
    @Mapping(target = "laserMachineName", source = "laserMachine.name")
    @Mapping(target = "imagePaths", source = "images", qualifiedByName = "mapImagePaths")
    @Mapping(target = "engravingParameters", ignore = true) // Handled manually or via another method if linked
    OrderResponse toResponse(Order order);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "order", ignore = true)
    EngravingParameter toEngravingEntity(EngravingParameterDTO dto);
    EngravingParameterDTO toEngravingDTO(EngravingParameter entity);

    @Named("mapUser")
    default User mapUser(Long id) {
        if (id == null) return null;
        return User.builder().id(id).build();
    }
    @Named("mapMaterial")
    default Material mapMaterial(Long id) {
        if (id == null) return null;
        return Material.builder().id(id).build();
    }
    @Named("mapLaserMachine")
    default com.laserorder.backend.entity.LaserMachine mapLaserMachine(Long id) {
        if (id == null) return null;
        return com.laserorder.backend.entity.LaserMachine.builder().id(id).build();
    }
    @Named("mapImages")
    default Set<Image> mapImages(List<Long> ids) {
        if (ids == null) return null;
        return ids.stream().map(id -> Image.builder().id(id).build()).collect(Collectors.toSet());
    }
    @Named("mapImagePaths")
    default List<String> mapImagePaths(Set<Image> images) {
        if (images == null) return null;
        return images.stream().map(Image::getFilePath).collect(Collectors.toList());
    }
}
