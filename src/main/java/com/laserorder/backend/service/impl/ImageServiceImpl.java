package com.laserorder.backend.service.impl;

import com.laserorder.backend.dto.request.CreateImageRequest;
import com.laserorder.backend.dto.response.ImageResponse;
import com.laserorder.backend.entity.Image;
import com.laserorder.backend.exception.UserNotFoundException;
import com.laserorder.backend.mapper.ImageMapper;
import com.laserorder.backend.repository.ImageRepository;
import com.laserorder.backend.repository.UserRepository;
import com.laserorder.backend.service.ImageService;
import com.laserorder.backend.service.R2StorageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
class ImageServiceImpl implements ImageService {

    private final ImageRepository imageRepository;
    private final UserRepository userRepository;
    private final ImageMapper imageMapper;
    private final R2StorageService r2StorageService;

    private static final String IMAGE_FOLDER = "images";

    @Override
    @Transactional
    public ImageResponse createImage(CreateImageRequest request) {
        log.info("Creating image for user: {}", request.getUserId());

        if (!userRepository.existsById(request.getUserId())) {
            throw new UserNotFoundException("User not found: " + request.getUserId());
        }

        Image image = imageMapper.toEntity(request);
        // We should set the user entity properly if needed, but mapper does it via builder with ID.
        // For strict integrity, let's fetch reference:
        image.setUser(userRepository.getReferenceById(request.getUserId()));

        return imageMapper.toResponse(imageRepository.save(image));
    }

    @Override
    @Transactional
    public ImageResponse uploadImage(MultipartFile file, Long userId, String imageType) {
        log.info("Uploading image for user: {}", userId);

        if (!userRepository.existsById(userId)) {
            throw new UserNotFoundException("User not found: " + userId);
        }

        // Upload file to R2 storage
        String fileKey = r2StorageService.uploadFile(file, IMAGE_FOLDER);
        String publicUrl = r2StorageService.getPublicUrl(fileKey);

        // Create image entity
        Image image = Image.builder()
            .user(userRepository.getReferenceById(userId))
            .filePath(publicUrl)
            .imageType(imageType)
                .createdAt(LocalDateTime.now())
            .build();

        Image savedImage = imageRepository.save(image);
        log.info("Image uploaded successfully with id: {}", savedImage.getId());

        return imageMapper.toResponse(savedImage);
    }

    @Override
    public List<ImageResponse> getImagesByUserId(Long userId) {
        return imageRepository.findByUserId(userId).stream()
            .map(imageMapper::toResponse)
            .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public ImageResponse saveProcessedImage(byte[] imageData, Long userId, String fileName, String imageType) {
        log.info("Saving processed image for user: {}, fileName: {}", userId, fileName);

        if (!userRepository.existsById(userId)) {
            throw new UserNotFoundException("User not found: " + userId);
        }

        // Determine content type from file name
        String contentType = determineContentType(fileName);
        
        // Upload byte array to R2 storage
        String fileKey = r2StorageService.uploadBytes(imageData, IMAGE_FOLDER, fileName, contentType);
        String publicUrl = r2StorageService.getPublicUrl(fileKey);

        // Create image entity
        Image image = Image.builder()
            .user(userRepository.getReferenceById(userId))
            .filePath(publicUrl)
            .imageType(imageType != null ? imageType : "ai_processed")
            .createdAt(LocalDateTime.now())
            .build();

        Image savedImage = imageRepository.save(image);
        log.info("Processed image saved successfully with id: {}", savedImage.getId());

        return imageMapper.toResponse(savedImage);
    }

    private String determineContentType(String fileName) {
        if (fileName == null) return "image/png";
        String lower = fileName.toLowerCase();
        if (lower.endsWith(".png")) return "image/png";
        if (lower.endsWith(".jpg") || lower.endsWith(".jpeg")) return "image/jpeg";
        if (lower.endsWith(".gif")) return "image/gif";
        if (lower.endsWith(".webp")) return "image/webp";
        return "image/png"; // default
    }
}
