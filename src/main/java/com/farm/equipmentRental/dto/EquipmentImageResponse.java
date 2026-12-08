package com.farm.equipmentRental.dto;

import com.farm.equipmentRental.entity.EquipmentImage;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EquipmentImageResponse {

    private Long id;
    private Long equipmentId;
    private String storagePath;
    /** Public URL built from Supabase bucket URL + storagePath */
    private String publicUrl;
    private int sortOrder;
    private LocalDateTime uploadedAt;

    public static EquipmentImageResponse fromEntity(EquipmentImage image, String supabasePublicBaseUrl) {
        if (image == null) return null;
        String publicUrl = null;
        if (supabasePublicBaseUrl != null && image.getStoragePath() != null) {
            publicUrl = supabasePublicBaseUrl + "/storage/v1/object/public/equipment-images/" + image.getStoragePath();
        }
        return EquipmentImageResponse.builder()
                .id(image.getId())
                .equipmentId(image.getEquipment() != null ? image.getEquipment().getId() : null)
                .storagePath(image.getStoragePath())
                .publicUrl(publicUrl)
                .sortOrder(image.getSortOrder())
                .uploadedAt(image.getUploadedAt())
                .build();
    }
}
