package com.farm.equipmentRental.dto;

import com.farm.equipmentRental.entity.Equipment;
import com.farm.equipmentRental.entity.enums.EquipmentCategory;
import com.farm.equipmentRental.entity.enums.EquipmentStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EquipmentResponse {

    private Long id;
    private String name;
    private String description;
    private EquipmentCategory category;
    private BigDecimal dailyRate;
    private BigDecimal securityDeposit;
    private boolean available;
    private EquipmentStatus status;
    private String imageUrl;
    /** All image URLs for this equipment listing (ordered). */
    private List<String> imageUrls;
    private String village;
    private String district;
    private String state;
    private String postalCode;
    /** Equipment pickup latitude (WGS-84). Null if not set. */
    private Double latitude;
    /** Equipment pickup longitude (WGS-84). Null if not set. */
    private Double longitude;
    /** Human-readable pickup address resolved from coordinates or entered manually. */
    private String pickupAddress;
    /** Distance in km from search origin, populated only by nearby-search queries. */
    private Double distanceKm;
    private Long ownerId;
    private String ownerName;
    private String ownerPhone;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static EquipmentResponse fromEntity(Equipment equipment) {
        if (equipment == null) {
            return null;
        }
        return EquipmentResponse.builder()
                .id(equipment.getId())
                .name(equipment.getName())
                .description(equipment.getDescription())
                .category(equipment.getCategory())
                .dailyRate(equipment.getDailyRate())
                .securityDeposit(equipment.getSecurityDeposit())
                .available(equipment.isAvailable())
                .status(equipment.getStatus())
                .imageUrl(equipment.getImageUrl())
                .village(equipment.getVillage())
                .district(equipment.getDistrict())
                .state(equipment.getState())
                .postalCode(equipment.getPostalCode())
                .latitude(equipment.getLatitude())
                .longitude(equipment.getLongitude())
                .pickupAddress(equipment.getPickupAddress())
                .ownerId(equipment.getOwner() != null ? equipment.getOwner().getId() : null)
                .ownerName(equipment.getOwner() != null ? equipment.getOwner().getFullName() : null)
                .ownerPhone(equipment.getOwner() != null ? equipment.getOwner().getPhone() : null)
                .createdAt(equipment.getCreatedAt())
                .updatedAt(equipment.getUpdatedAt())
                .build();
    }
}
