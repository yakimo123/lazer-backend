package com.laserorder.backend.service.impl;

import com.laserorder.backend.dto.request.CreateMaterialRequest;
import com.laserorder.backend.dto.response.MaterialResponse;
import com.laserorder.backend.entity.Material;
import com.laserorder.backend.mapper.MaterialMapper;
import com.laserorder.backend.repository.MaterialRepository;
import com.laserorder.backend.repository.MaterialSourceRepository;
import com.laserorder.backend.repository.MaterialTypeRepository;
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
    private final MaterialTypeRepository materialTypeRepository;
    private final MaterialSourceRepository materialSourceRepository;
    private final MaterialMapper materialMapper;

    @Override
    @Transactional
    public MaterialResponse createMaterial(CreateMaterialRequest request) {
        log.info("Creating material: {}", request.getName());

        // Validate type and source existence
        if (!materialTypeRepository.existsById(request.getMaterialTypeId())) {
           throw new RuntimeException("Material Type not found");
        }
        if (!materialSourceRepository.existsById(request.getMaterialSourceId())) {
            throw new RuntimeException("Material Source not found");
        }

        Material material = materialMapper.toEntity(request);
        // Since mapper only sets ID for relations, we rely on JPA or we should fetch entities if we want full object validity in context, 
        // but for save it's usually fine if we just reference by ID.
        // However, standard JPA with `new Entity` reference might fail if not attached or just by ID if using `getReferenceById`.
        // The mapper uses `builder().id(id).build()` which acts as a detached entity with ID.
        // Hibernate `save` will merge or link it? 
        // Actually, assigning an object with just ID to a relationship works for inserting standard foreign keys 
        // if CascadeType is MERGE or if we don't cascade. 
        // But better practice might be to fetch references:
        material.setMaterialType(materialTypeRepository.getReferenceById(request.getMaterialTypeId()));
        material.setMaterialSource(materialSourceRepository.getReferenceById(request.getMaterialSourceId()));

        return materialMapper.toResponse(materialRepository.save(material));
    }

    @Override
    public Page<MaterialResponse> getAllMaterials(Pageable pageable) {
        return materialRepository.findAll(pageable)
            .map(materialMapper::toResponse);
    }
}
