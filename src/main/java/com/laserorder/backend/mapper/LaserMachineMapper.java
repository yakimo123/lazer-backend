package com.laserorder.backend.mapper;

import com.laserorder.backend.dto.request.CreateLaserMachineRequest;
import com.laserorder.backend.dto.response.LaserMachineResponse;
import com.laserorder.backend.entity.LaserMachine;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface LaserMachineMapper {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "status", constant = "AVAILABLE")
    LaserMachine toEntity(CreateLaserMachineRequest request);

    LaserMachineResponse toResponse(LaserMachine entity);
}
