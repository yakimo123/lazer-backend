package com.laserorder.backend.mapper;

import com.laserorder.backend.dto.request.CreateMaterialRequest;
import com.laserorder.backend.dto.response.MaterialResponse;
import com.laserorder.backend.entity.Material;
import com.laserorder.backend.entity.MaterialSource;
import com.laserorder.backend.entity.MaterialType;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

@Mapper(componentModel = "spring")
public interface MaterialMapper {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "materialType", source = "materialTypeId", qualifiedByName = "mapType")
    @Mapping(target = "materialSource", source = "materialSourceId", qualifiedByName = "mapSource")
    Material toEntity(CreateMaterialRequest request);

    @Mapping(target = "materialType", source = "materialType.name")
    @Mapping(target = "materialSource", source = "materialSource.name")
    MaterialResponse toResponse(Material material);

    @Named("mapType")
    default MaterialType mapType(Long id) {
        if (id == null) return null;
        return MaterialType.builder().id(id).build();
    }

    @Named("mapSource")
    default MaterialSource mapSource(Long id) {
        if (id == null) return null;
        return MaterialSource.builder().id(id).build();
    }
}
