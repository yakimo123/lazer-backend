package com.laserorder.backend.service.impl;

import com.laserorder.backend.dto.request.CreateLaserMachineRequest;
import com.laserorder.backend.dto.request.UpdateLaserMachineRequest;
import com.laserorder.backend.dto.response.LaserMachineResponse;
import com.laserorder.backend.entity.LaserMachine;
import com.laserorder.backend.mapper.LaserMachineMapper;
import com.laserorder.backend.repository.LaserMachineRepository;
import com.laserorder.backend.service.LaserMachineService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
class LaserMachineServiceImpl implements LaserMachineService {

    private final LaserMachineRepository laserMachineRepository;
    private final LaserMachineMapper laserMachineMapper;

    @Override
    @Transactional
    public LaserMachineResponse create(CreateLaserMachineRequest request) {
        log.info("Creating laser machine: {}", request.getName());
        LaserMachine machine = laserMachineMapper.toEntity(request);
        return laserMachineMapper.toResponse(laserMachineRepository.save(machine));
    }

    @Override
    public List<LaserMachineResponse> getAll() {
        return laserMachineRepository.findAll().stream()
            .map(laserMachineMapper::toResponse)
            .collect(Collectors.toList());
    }

    @Override
    public LaserMachineResponse getById(Long id) {
        return laserMachineRepository.findById(id)
            .map(laserMachineMapper::toResponse)
            .orElseThrow(() -> new RuntimeException("LaserMachine not found: " + id));
    }

    @Override
    @Transactional
    public LaserMachineResponse update(Long id, UpdateLaserMachineRequest request) {
        log.info("Updating laser machine: {}", id);
        LaserMachine machine = laserMachineRepository.findById(id)
            .orElseThrow(() -> new RuntimeException("LaserMachine not found: " + id));
        laserMachineMapper.updateEntity(request, machine);
        return laserMachineMapper.toResponse(laserMachineRepository.save(machine));
    }

    @Override
    @Transactional
    public LaserMachineResponse updateStatus(Long id, String status) {
        log.info("Updating laser machine {} status to {}", id, status);
        LaserMachine machine = laserMachineRepository.findById(id)
            .orElseThrow(() -> new RuntimeException("LaserMachine not found: " + id));
        machine.setStatus(status);
        return laserMachineMapper.toResponse(laserMachineRepository.save(machine));
    }

    @Override
    @Transactional
    public void delete(Long id) {
        log.info("Deleting laser machine: {}", id);
        if (!laserMachineRepository.existsById(id)) {
            throw new RuntimeException("LaserMachine not found: " + id);
        }
        laserMachineRepository.deleteById(id);
    }
}
