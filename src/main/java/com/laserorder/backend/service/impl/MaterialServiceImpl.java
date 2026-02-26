package com.laserorder.backend.service.impl;

import com.laserorder.backend.dto.request.CreateMaterialRequest;
import com.laserorder.backend.dto.request.UpdateMaterialRequest;
import com.laserorder.backend.dto.response.MaterialResponse;
import com.laserorder.backend.entity.Material;
import com.laserorder.backend.mapper.MaterialMapper;
import com.laserorder.backend.repository.MaterialRepository;
import com.laserorder.backend.service.MaterialService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
class MaterialServiceImpl implements MaterialService {

    private final MaterialRepository materialRepository;
    private final MaterialMapper materialMapper;

    @Override
    @Transactional
    public MaterialResponse createMaterial(CreateMaterialRequest request) {
        log.info("Creating material: {}", request.getName());
        return materialMapper.toResponse(
            materialRepository.save(materialMapper.toEntity(request))
        );
    }

    @Override
    public Page<MaterialResponse> getAllMaterials(Pageable pageable) {
        return materialRepository.findAll(pageable)
            .map(materialMapper::toResponse);
    }

    @Override
    @Transactional
    public MaterialResponse updateMaterial(Long id, UpdateMaterialRequest request) {
        log.info("Updating material: {}", id);
        Material material = materialRepository.findById(id)
            .orElseThrow(() -> new RuntimeException("Material not found: " + id));
        materialMapper.updateEntity(request, material);
        return materialMapper.toResponse(materialRepository.save(material));
    }

    @Override
    @Transactional
    public void deleteMaterial(Long id) {
        log.info("Deleting material: {}", id);
        if (!materialRepository.existsById(id)) {
            throw new RuntimeException("Material not found: " + id);
        }
        materialRepository.deleteById(id);
    }
}
