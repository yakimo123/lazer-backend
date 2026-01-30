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

@Mapper(componentModel = "spring")
public interface OrderMapper {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "user", source = "userId", qualifiedByName = "mapUser")
    @Mapping(target = "material", source = "materialId", qualifiedByName = "mapMaterial")
    @Mapping(target = "originalImage", source = "originalImageId", qualifiedByName = "mapImage")
    @Mapping(target = "laserMachine", ignore = true) // assigned later
    @Mapping(target = "finalImagePath", ignore = true)
    @Mapping(target = "status", constant = "PENDING")
    @Mapping(target = "totalCost", constant = "0.0") // Calculated logic needed
    @Mapping(target = "createdAt", ignore = true)
    Order toEntity(CreateOrderRequest request);

    @Mapping(target = "userId", source = "user.id")
    @Mapping(target = "materialName", source = "material.name")
    @Mapping(target = "originalImagePath", source = "originalImage.filePath")
    @Mapping(target = "laserMachineName", source = "laserMachine.name")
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
    @Named("mapImage")
    default Image mapImage(Long id) {
        if (id == null) return null;
        return Image.builder().id(id).build();
    }
}
