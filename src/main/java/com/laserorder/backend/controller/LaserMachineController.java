package com.laserorder.backend.controller;

import com.laserorder.backend.dto.ApiResponse;
import com.laserorder.backend.dto.request.CreateLaserMachineRequest;
import com.laserorder.backend.dto.request.UpdateLaserMachineRequest;
import com.laserorder.backend.dto.request.UpdateLaserMachineStatusRequest;
import com.laserorder.backend.dto.response.LaserMachineResponse;
import com.laserorder.backend.service.LaserMachineService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/laser-machines")
@RequiredArgsConstructor
public class LaserMachineController {

    private final LaserMachineService laserMachineService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<LaserMachineResponse> create(@Valid @RequestBody CreateLaserMachineRequest request) {
        return ApiResponse.success(laserMachineService.create(request));
    }

    @GetMapping
    public ApiResponse<List<LaserMachineResponse>> getAll() {
        return ApiResponse.success(laserMachineService.getAll());
    }

    @GetMapping("/{id}")
    public ApiResponse<LaserMachineResponse> getById(@PathVariable Long id) {
        return ApiResponse.success(laserMachineService.getById(id));
    }

    @PutMapping("/{id}")
    public ApiResponse<LaserMachineResponse> update(
            @PathVariable Long id,
            @Valid @RequestBody UpdateLaserMachineRequest request) {
        return ApiResponse.success(laserMachineService.update(id, request));
    }

    /**
     * Manual status override by admin.
     * Automatic transitions (AVAILABLE ↔ BUSY) are driven by order processing lifecycle.
     */
    @PatchMapping("/{id}/status")
    public ApiResponse<LaserMachineResponse> updateStatus(
            @PathVariable Long id,
            @Valid @RequestBody UpdateLaserMachineStatusRequest request) {
        return ApiResponse.success(laserMachineService.updateStatus(id, request.getStatus()));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        laserMachineService.delete(id);
    }
}
