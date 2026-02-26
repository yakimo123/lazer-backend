package com.laserorder.backend.mapper;

import com.laserorder.backend.dto.request.CreateMaterialRequest;
import com.laserorder.backend.dto.request.UpdateMaterialRequest;
import com.laserorder.backend.dto.response.MaterialResponse;
import com.laserorder.backend.entity.Material;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;

@Mapper(componentModel = "spring")
public interface MaterialMapper {

    @Mapping(target = "id", ignore = true)
    Material toEntity(CreateMaterialRequest request);

    MaterialResponse toResponse(Material material);

    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "id", ignore = true)
    void updateEntity(UpdateMaterialRequest request, @MappingTarget Material entity);
}
