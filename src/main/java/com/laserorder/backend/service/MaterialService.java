package com.laserorder.backend.service;

import com.laserorder.backend.dto.request.CreateMaterialRequest;
import com.laserorder.backend.dto.response.MaterialResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface MaterialService {
    MaterialResponse createMaterial(CreateMaterialRequest request);
    Page<MaterialResponse> getAllMaterials(Pageable pageable);
}
