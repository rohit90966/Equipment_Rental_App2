package com.farm.equipmentRental.dto;

import com.farm.equipmentRental.entity.enums.EquipmentCategory;
import com.farm.equipmentRental.entity.enums.EquipmentStatus;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EquipmentUpdateRequest {

    @Size(max = 150, message = "Equipment name must not exceed 150 characters")
    private String name;

    @Size(max = 2000, message = "Description must not exceed 2000 characters")
    private String description;

    private EquipmentCategory category;

    @DecimalMin(value = "0.00", inclusive = true, message = "Daily rate cannot be negative")
    private BigDecimal dailyRate;

    @DecimalMin(value = "0.00", inclusive = true, message = "Security deposit cannot be negative")
    private BigDecimal securityDeposit;

    private Boolean available;

    private EquipmentStatus status;

    @Size(max = 255, message = "Image URL must not exceed 255 characters")
    private String imageUrl;

    @Size(max = 150, message = "Village must not exceed 150 characters")
    private String village;

    @Size(max = 100, message = "District must not exceed 100 characters")
    private String district;

    @Size(max = 100, message = "State must not exceed 100 characters")
    private String state;

    @Size(max = 10, message = "Postal code must not exceed 10 characters")
    private String postalCode;
}
