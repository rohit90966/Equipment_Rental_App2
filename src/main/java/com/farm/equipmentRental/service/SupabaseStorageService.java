package com.farm.equipmentRental.service;

import com.farm.equipmentRental.config.SupabaseStorageConfig;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.UUID;

@Service
public class SupabaseStorageService {

    private static final String BUCKET_NAME = "equipment-images";
    private static final long MAX_FILE_SIZE = 50 * 1024 * 1024;

    private final RestClient restClient;
    private final SupabaseStorageConfig storageConfig;

    public SupabaseStorageService(SupabaseStorageConfig storageConfig) {
        this.storageConfig = storageConfig;
        this.restClient = RestClient.builder().build();
    }

    public String uploadImage(MultipartFile file) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Please select an image.");
        }

        if (file.getSize() > MAX_FILE_SIZE) {
            throw new IllegalArgumentException(
                    "Image size must not exceed 5 MB.");
        }

        String contentType = file.getContentType();

        if (contentType == null ||
                !(contentType.equals("image/jpeg") ||
                        contentType.equals("image/png") ||
                        contentType.equals("image/webp"))) {
            throw new IllegalArgumentException(
                    "Only JPEG, PNG, and WebP images are allowed.");
        }

        String extension = switch (contentType) {
            case "image/jpeg" -> ".jpg";
            case "image/png" -> ".png";
            case "image/webp" -> ".webp";
            default -> throw new IllegalArgumentException(
                    "Unsupported image format.");
        };

        String fileName = UUID.randomUUID() + extension;

        String uploadUrl = storageConfig.getSupabaseUrl()
                + "/storage/v1/object/"
                + BUCKET_NAME + "/" + fileName;

        restClient.post()
                .uri(uploadUrl)
                .header("apikey", storageConfig.getSupabaseSecretKey())
                .header(HttpHeaders.AUTHORIZATION,
                        "Bearer " + storageConfig.getSupabaseSecretKey())
                .header(HttpHeaders.CONTENT_TYPE, contentType)
                .header("x-upsert", "false")
                .body(file.getBytes())
                .retrieve()
                .toBodilessEntity();

        return fileName;
    }
}