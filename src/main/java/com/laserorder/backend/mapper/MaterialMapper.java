package com.laserorder.backend.mapper;

import com.laserorder.backend.dto.request.CreateMaterialRequest;
import com.laserorder.backend.dto.response.MaterialResponse;
import com.laserorder.backend.entity.Material;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface MaterialMapper {

    @Mapping(target = "id", ignore = true)
    Material toEntity(CreateMaterialRequest request);

    MaterialResponse toResponse(Material material);
}
