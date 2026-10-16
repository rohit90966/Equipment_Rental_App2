package com.farm.equipmentRental.dto;

import jakarta.validation.constraints.NotNull;

public class CreateOrderRequest {

    private Long amount;

    private String currency;

    private String receipt;

    @NotNull(message = "Booking ID is required")
    private Long bookingId;

    public CreateOrderRequest() {
    }

    public CreateOrderRequest(Long amount, String currency, String receipt, Long bookingId) {
        this.amount = amount;
        this.currency = currency;
        this.receipt = receipt;
        this.bookingId = bookingId;
    }

    public Long getAmount() {
        return amount;
    }

    public void setAmount(Long amount) {
        this.amount = amount;
    }

    public String getCurrency() {
        return currency;
    }

    public void setCurrency(String currency) {
        this.currency = currency;
    }

    public String getReceipt() {
        return receipt;
    }

    public void setReceipt(String receipt) {
        this.receipt = receipt;
    }

    public Long getBookingId() {
        return bookingId;
    }

    public void setBookingId(Long bookingId) {
        this.bookingId = bookingId;
    }
}
