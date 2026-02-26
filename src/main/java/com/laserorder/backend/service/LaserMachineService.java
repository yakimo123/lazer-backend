package com.laserorder.backend.service;

import com.laserorder.backend.dto.request.CreateLaserMachineRequest;
import com.laserorder.backend.dto.request.UpdateLaserMachineRequest;
import com.laserorder.backend.dto.response.LaserMachineResponse;

import java.util.List;

public interface LaserMachineService {
    LaserMachineResponse create(CreateLaserMachineRequest request);
    List<LaserMachineResponse> getAll();
    LaserMachineResponse getById(Long id);
    LaserMachineResponse update(Long id, UpdateLaserMachineRequest request);
    LaserMachineResponse updateStatus(Long id, String status);
    void delete(Long id);
}
