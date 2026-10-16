package com.farm.equipmentRental.dto;

import com.farm.equipmentRental.entity.enums.BookingStatus;
import com.farm.equipmentRental.entity.enums.PaymentStatus;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class PaymentStatusResponse {

    private Long bookingId;
    private BookingStatus bookingStatus;
    private PaymentStatus paymentStatus;
    private String orderId;
    private String paymentId;
}
