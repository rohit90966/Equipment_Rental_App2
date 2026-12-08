package com.farm.equipmentRental.service;

import com.farm.equipmentRental.config.SupabaseStorageConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.UUID;

@Service
public class SupabaseStorageService {

    private static final Logger log = LoggerFactory.getLogger(SupabaseStorageService.class);
    private static final String BUCKET_NAME = "equipment-images";
    private static final long MAX_FILE_SIZE = 10 * 1024 * 1024; // 10 MB

    private final RestClient restClient;
    private final SupabaseStorageConfig storageConfig;

    public SupabaseStorageService(SupabaseStorageConfig storageConfig) {
        this.storageConfig = storageConfig;
        this.restClient = RestClient.builder().build();
    }

    /**
     * Uploads an image to Supabase Storage and returns the storage path (not a full URL).
     * The caller must keep the returned path for later deletion.
     *
     * @param file      the uploaded file
     * @param prefix    storage path prefix, e.g. "equipment/42/" — must not be null
     * @return storage path relative to the bucket, e.g. "equipment/42/uuid.jpg"
     */
    public String uploadImage(MultipartFile file, String prefix) throws IOException {
        validateFile(file);

        String contentType = file.getContentType();
        String extension = getExtension(contentType);
        String storagePath = (prefix != null ? prefix : "") + UUID.randomUUID() + extension;

        String uploadUrl = storageConfig.getSupabaseUrl()
                + "/storage/v1/object/"
                + BUCKET_NAME + "/" + storagePath;

        log.info("Uploading image to Supabase: path={}, size={} bytes", storagePath, file.getSize());

        restClient.post()
                .uri(uploadUrl)
                .header("apikey", storageConfig.getSupabaseSecretKey())
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + storageConfig.getSupabaseSecretKey())
                .header(HttpHeaders.CONTENT_TYPE, contentType)
                .header("x-upsert", "false")
                .body(file.getBytes())
                .retrieve()
                .toBodilessEntity();

        log.info("Image uploaded successfully: {}", storagePath);
        return storagePath;
    }

    /**
     * Legacy overload for backward compatibility (no prefix, root bucket path).
     */
    public String uploadImage(MultipartFile file) throws IOException {
        return uploadImage(file, "");
    }

    /**
     * Deletes an object from Supabase Storage by its storage path.
     * Logs a warning if deletion fails but does not throw to avoid blocking database operations.
     *
     * @param storagePath the path returned by uploadImage
     */
    public void deleteImage(String storagePath) {
        if (storagePath == null || storagePath.isBlank()) {
            return;
        }
        try {
            String deleteUrl = storageConfig.getSupabaseUrl()
                    + "/storage/v1/object/"
                    + BUCKET_NAME + "/" + storagePath;

            restClient.delete()
                    .uri(deleteUrl)
                    .header("apikey", storageConfig.getSupabaseSecretKey())
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + storageConfig.getSupabaseSecretKey())
                    .retrieve()
                    .toBodilessEntity();

            log.info("Deleted image from Supabase: {}", storagePath);
        } catch (Exception e) {
            log.warn("Failed to delete image from Supabase storage: path={}, error={}", storagePath, e.getMessage());
        }
    }

    /**
     * Builds the public URL for an image given its storage path.
     * Only valid if the bucket has public read access configured.
     */
    public String getPublicUrl(String storagePath) {
        if (storagePath == null || storagePath.isBlank()) return null;
        return getPublicUrlBase() + "/storage/v1/object/public/" + BUCKET_NAME + "/" + storagePath;
    }

    /**
     * Returns the base URL of the Supabase project for constructing public storage URLs.
     */
    public String getPublicUrlBase() {
        return storageConfig.getSupabaseUrl();
    }

    private void validateFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Please select an image file.");
        }
        if (file.getSize() > MAX_FILE_SIZE) {
            throw new IllegalArgumentException("Image size must not exceed 10 MB.");
        }
        String contentType = file.getContentType();
        if (contentType == null ||
                !(contentType.equals("image/jpeg") ||
                  contentType.equals("image/png") ||
                  contentType.equals("image/webp"))) {
            throw new IllegalArgumentException("Only JPEG, PNG, and WebP images are allowed.");
        }
    }

    private String getExtension(String contentType) {
        return switch (contentType) {
            case "image/jpeg" -> ".jpg";
            case "image/png" -> ".png";
            case "image/webp" -> ".webp";
            default -> throw new IllegalArgumentException("Unsupported image format.");
        };
    }
}