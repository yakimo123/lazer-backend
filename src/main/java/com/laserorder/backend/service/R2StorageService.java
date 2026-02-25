package com.laserorder.backend.service;

import org.springframework.web.multipart.MultipartFile;

/**
 * Service interface for Cloudflare R2 storage operations.
 */
public interface R2StorageService {
    
    /**
     * Uploads a file to R2 storage.
     *
     * @param file   the file to upload
     * @param folder the folder/prefix in the bucket
     * @return the file key (path) in the bucket
     */
    String uploadFile(MultipartFile file, String folder);
    
    /**
     * Uploads byte array data to R2 storage.
     *
     * @param data        the byte array to upload
     * @param folder      the folder/prefix in the bucket
     * @param fileName    the file name
     * @param contentType the content type (e.g., "image/png")
     * @return the file key (path) in the bucket
     */
    String uploadBytes(byte[] data, String folder, String fileName, String contentType);
    
    /**
     * Deletes a file from R2 storage.
     *
     * @param fileKey the file key to delete
     */
    void deleteFile(String fileKey);
    
    /**
     * Gets the public URL for a file.
     *
     * @param fileKey the file key
     * @return the public URL
     */
    String getPublicUrl(String fileKey);

    /**
     * Downloads a file from R2 storage.
     *
     * @param fileKey the file key
     * @return the byte array of the file
     */
    byte[] downloadFile(String fileKey);
}
