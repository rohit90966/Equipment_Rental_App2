package com.farm.equipmentRental.dto;

import com.farm.equipmentRental.entity.Booking;
import com.farm.equipmentRental.entity.enums.BookingStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BookingResponse {

    private Long id;
    private Long equipmentId;
    private String equipmentName;
    private Long renterId;
    private String renterName;
    private LocalDate startDate;
    private LocalDate endDate;
    private BigDecimal dailyRate;
    private long totalDays;
    private BigDecimal totalAmount;
    private BookingStatus status;
    private String notes;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private String orderId;
    private Long checkoutAmount;
    private String checkoutCurrency;
    private String razorpayKeyId;

    public static BookingResponse fromEntity(Booking booking) {
        if (booking == null) {
            return null;
        }
        return BookingResponse.builder()
                .id(booking.getId())
                .equipmentId(booking.getEquipment() != null ? booking.getEquipment().getId() : null)
                .equipmentName(booking.getEquipment() != null ? booking.getEquipment().getName() : null)
                .renterId(booking.getRenter() != null ? booking.getRenter().getId() : null)
                .renterName(booking.getRenter() != null ? booking.getRenter().getFullName() : null)
                .startDate(booking.getStartDate())
                .endDate(booking.getEndDate())
                .dailyRate(booking.getDailyRate())
                .totalDays(booking.getTotalDays())
                .totalAmount(booking.getTotalAmount())
                .status(booking.getStatus())
                .notes(booking.getNotes())
                .createdAt(booking.getCreatedAt())
                .updatedAt(booking.getUpdatedAt())
                .build();
    }
}
