package com.laserorder.backend.controller;

import com.laserorder.backend.dto.request.CreateMaterialRequest;
import com.laserorder.backend.dto.request.UpdateMaterialRequest;
import com.laserorder.backend.dto.ApiResponse;
import com.laserorder.backend.dto.response.MaterialResponse;
import com.laserorder.backend.service.MaterialService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/materials")
@RequiredArgsConstructor
public class MaterialController {

    private final MaterialService materialService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<MaterialResponse> create(@Valid @RequestBody CreateMaterialRequest request) {
        return ApiResponse.success(materialService.createMaterial(request));
    }

    @GetMapping
    public ApiResponse<Page<MaterialResponse>> getAll(
            @PageableDefault(size = 20, sort = "id", direction = Sort.Direction.DESC) Pageable pageable) {
        return ApiResponse.success(materialService.getAllMaterials(pageable));
    }

    @PutMapping("/{id}")
    public ApiResponse<MaterialResponse> update(
            @PathVariable Long id,
            @Valid @RequestBody UpdateMaterialRequest request) {
        return ApiResponse.success(materialService.updateMaterial(id, request));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        materialService.deleteMaterial(id);
    }
}
