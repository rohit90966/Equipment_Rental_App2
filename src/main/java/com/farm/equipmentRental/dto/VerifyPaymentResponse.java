package com.farm.equipmentRental.dto;

public class VerifyPaymentResponse {

    private boolean success;
    private String message;
    private String paymentId;
    private String orderId;
    private Long bookingId;

    public VerifyPaymentResponse() {
    }

    public VerifyPaymentResponse(boolean success, String message, String paymentId, String orderId, Long bookingId) {
        this.success = success;
        this.message = message;
        this.paymentId = paymentId;
        this.orderId = orderId;
        this.bookingId = bookingId;
    }

    public boolean isSuccess() {
        return success;
    }

    public void setSuccess(boolean success) {
        this.success = success;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getPaymentId() {
        return paymentId;
    }

    public void setPaymentId(String paymentId) {
        this.paymentId = paymentId;
    }

    public String getOrderId() {
        return orderId;
    }

    public void setOrderId(String orderId) {
        this.orderId = orderId;
    }

    public Long getBookingId() {
        return bookingId;
    }

    public void setBookingId(Long bookingId) {
        this.bookingId = bookingId;
    }
}
