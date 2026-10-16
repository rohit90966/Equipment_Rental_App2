package com.farm.equipmentRental.controller;

import com.farm.equipmentRental.dto.CreateOrderRequest;
import com.farm.equipmentRental.dto.CreateOrderResponse;
import com.farm.equipmentRental.dto.VerifyPaymentRequest;
import com.farm.equipmentRental.dto.VerifyPaymentResponse;
import com.farm.equipmentRental.dto.PaymentStatusResponse;
import com.farm.equipmentRental.service.RazorpayService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class RazorpayController {

    private final RazorpayService razorpayService;

    public RazorpayController(RazorpayService razorpayService) {
        this.razorpayService = razorpayService;
    }

    /**
     * STEP 1: Create Order
     * Endpoint: POST /api/create-order
     * Returns: { "order_id": "...", "amount": 100, "currency": "INR", ... }
     */
    @PostMapping("/create-order")
    public ResponseEntity<CreateOrderResponse> createOrder(
            @Valid @RequestBody CreateOrderRequest request) {

        CreateOrderResponse response = razorpayService.createOrder(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /**
     * STEP 2: Verify Payment Signature
     * Endpoint: POST /api/verify-payment
     * Returns: { "success": true, "message": "...", "paymentId": "..." }
     */
    @PostMapping("/verify-payment")
    public ResponseEntity<VerifyPaymentResponse> verifyPayment(
            @Valid @RequestBody VerifyPaymentRequest request) {

        VerifyPaymentResponse response = razorpayService.verifyPayment(request);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/bookings/{bookingId}/payment-status")
    public ResponseEntity<PaymentStatusResponse> getPaymentStatus(@PathVariable Long bookingId) {
        return ResponseEntity.ok(razorpayService.getPaymentStatus(bookingId));
    }

    /**
     * Webhook endpoint for asynchronous Razorpay payment reconciliation.
     * Verifies X-Razorpay-Signature and reconciles payment/booking status.
     */
    @PostMapping("/razorpay-webhook")
    public ResponseEntity<Void> handleWebhook(
            @RequestHeader(value = "X-Razorpay-Signature", required = false) String signature,
            @RequestBody String payload) {
        razorpayService.processWebhook(payload, signature);
        return ResponseEntity.ok().build();
    }
}
