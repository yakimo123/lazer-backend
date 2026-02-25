package com.laserorder.backend.service.impl;

import com.laserorder.backend.config.R2StorageProperties;
import com.laserorder.backend.exception.FileStorageException;
import com.laserorder.backend.service.R2StorageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.S3Exception;
import software.amazon.awssdk.core.ResponseBytes;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;

import java.io.IOException;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
class R2StorageServiceImpl implements R2StorageService {

    private final S3Client s3Client;
    private final R2StorageProperties r2Properties;

    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of(
        "image/jpeg",
        "image/jpg", 
        "image/png",
        "image/gif",
        "image/webp"
    );

    private static final long MAX_FILE_SIZE = 10 * 1024 * 1024; // 10MB

    @Override
    public String uploadFile(MultipartFile file, String folder) {
        validateFile(file);

        String originalFilename = StringUtils.cleanPath(file.getOriginalFilename());
        String extension = getFileExtension(originalFilename);
        String uniqueFileName = UUID.randomUUID().toString() + extension;
        String fileKey = folder + "/" + uniqueFileName;

        try {
            PutObjectRequest putObjectRequest = PutObjectRequest.builder()
                .bucket(r2Properties.getBucketName())
                .key(fileKey)
                .contentType(file.getContentType())
                .contentLength(file.getSize())
                .build();

            s3Client.putObject(putObjectRequest, RequestBody.fromInputStream(file.getInputStream(), file.getSize()));

            log.info("Successfully uploaded file: {} to R2 bucket: {}", fileKey, r2Properties.getBucketName());
            return fileKey;

        } catch (S3Exception e) {
            log.error("Failed to upload file to R2: {}", e.getMessage());
            throw new FileStorageException("Failed to upload file to R2 storage", e);
        } catch (IOException e) {
            log.error("Failed to read file: {}", e.getMessage());
            throw new FileStorageException("Failed to read file content", e);
        }
    }

    @Override
    public void deleteFile(String fileKey) {
        try {
            DeleteObjectRequest deleteObjectRequest = DeleteObjectRequest.builder()
                .bucket(r2Properties.getBucketName())
                .key(fileKey)
                .build();

            s3Client.deleteObject(deleteObjectRequest);
            log.info("Successfully deleted file: {} from R2 bucket", fileKey);

        } catch (S3Exception e) {
            log.error("Failed to delete file from R2: {}", e.getMessage());
            throw new FileStorageException("Failed to delete file from R2 storage", e);
        }
    }

    @Override
    public String uploadBytes(byte[] data, String folder, String fileName, String contentType) {
        if (data == null || data.length == 0) {
            throw new FileStorageException("Byte data is empty or null");
        }

        String fileKey = folder + "/" + fileName;

        try {
            PutObjectRequest putObjectRequest = PutObjectRequest.builder()
                .bucket(r2Properties.getBucketName())
                .key(fileKey)
                .contentType(contentType)
                .contentLength((long) data.length)
                .build();

            s3Client.putObject(putObjectRequest, RequestBody.fromBytes(data));

            log.info("Successfully uploaded byte data: {} to R2 bucket: {}", fileKey, r2Properties.getBucketName());
            return fileKey;

        } catch (S3Exception e) {
            log.error("Failed to upload byte data to R2: {}", e.getMessage());
            throw new FileStorageException("Failed to upload byte data to R2 storage", e);
        }
    }

    @Override
    public String getPublicUrl(String fileKey) {
        String publicUrl = r2Properties.getPublicUrl();
        if (StringUtils.hasText(publicUrl)) {
            // Use configured public URL (for public buckets or custom domain)
            return publicUrl.endsWith("/") 
                ? publicUrl + fileKey 
                : publicUrl + "/" + fileKey;
        }
        // Fall back to endpoint URL
        return r2Properties.getEndpoint() + "/" + r2Properties.getBucketName() + "/" + fileKey;
    }

    @Override
    public byte[] downloadFile(String fileKey) {
        try {
            GetObjectRequest getObjectRequest = GetObjectRequest.builder()
                .bucket(r2Properties.getBucketName())
                .key(fileKey)
                .build();
            ResponseBytes<GetObjectResponse> objectBytes = s3Client.getObjectAsBytes(getObjectRequest);
            return objectBytes.asByteArray();
        } catch (S3Exception e) {
            log.error("Failed to download file from R2: {}", e.getMessage());
            throw new FileStorageException("Failed to download file from R2 storage", e);
        }
    }

    private void validateFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new FileStorageException("File is empty or null");
        }

        if (file.getSize() > MAX_FILE_SIZE) {
            throw new FileStorageException("File size exceeds maximum allowed size of 10MB");
        }

        String contentType = file.getContentType();
        if (contentType == null || !ALLOWED_CONTENT_TYPES.contains(contentType.toLowerCase())) {
            throw new FileStorageException("Invalid file type. Allowed types: jpg, jpeg, png, gif, webp");
        }
    }

    private String getFileExtension(String filename) {
        if (filename == null || !filename.contains(".")) {
            return "";
        }
        return filename.substring(filename.lastIndexOf("."));
    }
}
