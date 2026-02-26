package com.laserorder.backend.mapper;

import com.laserorder.backend.dto.request.CreateLaserMachineRequest;
import com.laserorder.backend.dto.request.UpdateLaserMachineRequest;
import com.laserorder.backend.dto.response.LaserMachineResponse;
import com.laserorder.backend.entity.LaserMachine;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;

@Mapper(componentModel = "spring")
public interface LaserMachineMapper {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "status", constant = "AVAILABLE")
    LaserMachine toEntity(CreateLaserMachineRequest request);

    LaserMachineResponse toResponse(LaserMachine entity);

    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "status", ignore = true)
    void updateEntity(UpdateLaserMachineRequest request, @MappingTarget LaserMachine entity);
}
