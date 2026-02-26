package com.laserorder.backend.mapper;

import com.laserorder.backend.dto.request.CreatePrintPricingRequest;
import com.laserorder.backend.dto.response.PrintPricingResponse;
import com.laserorder.backend.entity.LaserMachine;
import com.laserorder.backend.entity.Material;
import com.laserorder.backend.entity.PrintPricing;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

@Mapper(componentModel = "spring", uses = {MaterialMapper.class, LaserMachineMapper.class})
public interface PrintPricingMapper {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "material", source = "materialId", qualifiedByName = "mapMaterial")
    @Mapping(target = "laserMachine", source = "laserMachineId", qualifiedByName = "mapLaserMachine")
    @Mapping(target = "basePrice", source = "basePrice")
    PrintPricing toEntity(CreatePrintPricingRequest request);

    @Mapping(target = "material", source = "material")
    @Mapping(target = "laserMachine", source = "laserMachine")
    PrintPricingResponse toResponse(PrintPricing entity);

    @Named("mapMaterial")
    default Material mapMaterial(Long id) {
        if (id == null) return null;
        return Material.builder().id(id).build();
    }

    @Named("mapLaserMachine")
    default LaserMachine mapLaserMachine(Long id) {
        if (id == null) return null;
        return LaserMachine.builder().id(id).build();
    }
}
