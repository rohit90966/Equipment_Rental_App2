package com.farm.equipmentRental.service;

import com.farm.equipmentRental.config.RazorpayConfig;
import com.farm.equipmentRental.dto.CreateOrderRequest;
import com.farm.equipmentRental.dto.CreateOrderResponse;
import com.farm.equipmentRental.dto.VerifyPaymentRequest;
import com.farm.equipmentRental.dto.VerifyPaymentResponse;
import com.farm.equipmentRental.dto.PaymentStatusResponse;
import com.farm.equipmentRental.entity.Booking;
import com.farm.equipmentRental.entity.Payment;
import com.farm.equipmentRental.entity.User;
import com.farm.equipmentRental.entity.enums.BookingStatus;
import com.farm.equipmentRental.entity.enums.PaymentStatus;
import com.farm.equipmentRental.entity.enums.UserRole;
import com.farm.equipmentRental.exception.BadRequestException;
import com.farm.equipmentRental.exception.ForbiddenOperationException;
import com.farm.equipmentRental.exception.ResourceNotFoundException;
import com.farm.equipmentRental.kafka.EmailProducer;
import com.farm.equipmentRental.kafka.events.EmailEvent;
import com.farm.equipmentRental.repository.BookingRepository;
import com.farm.equipmentRental.repository.PaymentRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.RestClient;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Service
public class RazorpayService {

    private static final Logger log = LoggerFactory.getLogger(RazorpayService.class);
    private static final String RAZORPAY_ORDERS_URL = "https://api.razorpay.com/v1/orders";
    private static final String HMAC_SHA256 = "HmacSHA256";

    private final RazorpayConfig razorpayConfig;
    private final PaymentRepository paymentRepository;
    private final BookingRepository bookingRepository;
    private final CurrentUserService currentUserService;
    private final EmailProducer emailProducer;
    private final RestClient restClient;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public RazorpayService(
            RazorpayConfig razorpayConfig,
            PaymentRepository paymentRepository,
            BookingRepository bookingRepository,
            CurrentUserService currentUserService,
            EmailProducer emailProducer) {
        this.razorpayConfig = razorpayConfig;
        this.paymentRepository = paymentRepository;
        this.bookingRepository = bookingRepository;
        this.currentUserService = currentUserService;
        this.emailProducer = emailProducer;
        this.restClient = RestClient.builder().build();
    }

    /**
     * STEP 1: Create Order via Razorpay REST API for a user request
     */
    @Transactional
    public CreateOrderResponse createOrder(CreateOrderRequest request) {
        if (request.getBookingId() == null) {
            throw new BadRequestException("Booking ID is required to create a payment order.");
        }

        User currentUser = currentUserService.getCurrentUser();
        Booking booking = bookingRepository.findById(request.getBookingId())
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found"));

        if (booking.getRenter() == null || !booking.getRenter().getId().equals(currentUser.getId())) {
            throw new ForbiddenOperationException("You are not authorized to pay for this booking");
        }

        if (booking.getStatus() != BookingStatus.PENDING_PAYMENT) {
            throw new BadRequestException("This booking is not awaiting payment (current status: " + booking.getStatus() + ").");
        }

        return createOrderInternal(booking, request.getReceipt());
    }

    /**
     * Helper to create or reuse an order directly when a booking is created
     */
    @Transactional
    public CreateOrderResponse createOrderForBooking(Booking booking) {
        if (booking == null || booking.getId() == null) {
            return null;
        }
        return createOrderInternal(booking, "bkg_" + booking.getId());
    }

    private CreateOrderResponse createOrderInternal(Booking booking, String customReceipt) {
        long amountInPaise = booking.getTotalAmount().movePointRight(2).longValueExact();
        if (amountInPaise < 100) {
            throw new BadRequestException("Booking amount must be at least 100 paise.");
        }

        Payment payment = paymentRepository.findByBookingId(booking.getId()).orElseGet(Payment::new);
        if (payment.getStatus() == PaymentStatus.PAID || payment.getStatus() == PaymentStatus.SUCCESS) {
            throw new BadRequestException("This booking has already been paid.");
        }

        // Reuse existing pending Razorpay order if available
        if (payment.getRazorpayOrderId() != null && payment.getStatus() == PaymentStatus.PENDING) {
            CreateOrderResponse existing = new CreateOrderResponse(
                    payment.getRazorpayOrderId(), amountInPaise, "INR", "bkg_" + booking.getId(), "created");
            existing.setKeyId(razorpayConfig.getKeyId());
            return existing;
        }

        String currency = "INR";
        String receipt = (customReceipt != null && !customReceipt.isBlank())
                ? customReceipt
                : "rcpt_" + UUID.randomUUID().toString().substring(0, 12);

        Map<String, Object> orderPayload = new HashMap<>();
        orderPayload.put("amount", amountInPaise);
        orderPayload.put("currency", currency);
        orderPayload.put("receipt", receipt);

        Map<String, String> notes = new HashMap<>();
        notes.put("booking_id", String.valueOf(booking.getId()));
        orderPayload.put("notes", notes);

        String authHeader = getBasicAuthHeader();

        try {
            log.info("Creating Razorpay order for booking #{}, amount: {} {}, receipt: {}",
                    booking.getId(), amountInPaise, currency, receipt);

            @SuppressWarnings("unchecked")
            Map<String, Object> response = restClient.post()
                    .uri(RAZORPAY_ORDERS_URL)
                    .header(HttpHeaders.AUTHORIZATION, authHeader)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(orderPayload)
                    .retrieve()
                    .body(Map.class);

            if (response == null || !response.containsKey("id")) {
                throw new RuntimeException("Empty or invalid response received from Razorpay API.");
            }

            String orderId = (String) response.get("id");
            Number amountVal = (Number) response.get("amount");
            String status = (String) response.get("status");

            log.info("Successfully created Razorpay order: {} for booking #{}", orderId, booking.getId());

            CreateOrderResponse result = new CreateOrderResponse(
                    orderId,
                    amountVal != null ? amountVal.longValue() : amountInPaise,
                    currency,
                    receipt,
                    status
            );
            result.setKeyId(razorpayConfig.getKeyId());

            payment.setBooking(booking);
            payment.setAmount(booking.getTotalAmount());
            payment.setStatus(PaymentStatus.PENDING);
            payment.setPaymentProvider("RAZORPAY");
            payment.setRazorpayOrderId(orderId);
            paymentRepository.save(payment);

            return result;

        } catch (HttpClientErrorException.Unauthorized e) {
            log.error("Razorpay authentication failed: check KEY_ID and KEY_SECRET credentials.", e);
            throw new RuntimeException("Razorpay authentication failed: invalid credentials.", e);
        } catch (HttpClientErrorException | HttpServerErrorException e) {
            log.error("Razorpay API error: {} - Body: {}", e.getStatusCode(), e.getResponseBodyAsString(), e);
            throw new RuntimeException("Razorpay API error: " + e.getResponseBodyAsString(), e);
        } catch (Exception e) {
            log.error("Unexpected error creating Razorpay order: {}", e.getMessage(), e);
            throw new RuntimeException("Failed to create Razorpay order: " + e.getMessage(), e);
        }
    }

    /**
     * STEP 2: Verify Payment Signature
     * Algorithm: HMAC-SHA256(order_id + "|" + payment_id, KEY_SECRET)
     * Compares computed signature with razorpay_signature in constant time.
     */
    @Transactional
    public VerifyPaymentResponse verifyPayment(VerifyPaymentRequest request) {
        if (request.getRazorpayOrderId() == null || request.getRazorpayOrderId().isBlank()
                || request.getRazorpayPaymentId() == null || request.getRazorpayPaymentId().isBlank()
                || request.getRazorpaySignature() == null || request.getRazorpaySignature().isBlank()) {
            throw new BadRequestException("Missing required Razorpay payment verification fields.");
        }

        String data = request.getRazorpayOrderId() + "|" + request.getRazorpayPaymentId();
        String expectedSignature = calculateHmacSha256(data, razorpayConfig.getKeySecret());

        boolean isValid = MessageDigest.isEqual(
                expectedSignature.getBytes(StandardCharsets.UTF_8),
                request.getRazorpaySignature().getBytes(StandardCharsets.UTF_8)
        );

        if (!isValid) {
            log.warn("Razorpay signature verification failed for order: {}, payment: {}",
                    request.getRazorpayOrderId(), request.getRazorpayPaymentId());
            throw new BadRequestException("Payment verification failed: Signature mismatch.");
        }

        if (request.getBookingId() == null) {
            throw new BadRequestException("Booking ID is required for payment verification.");
        }

        User currentUser = currentUserService.getCurrentUser();
        Booking booking = bookingRepository.findById(request.getBookingId())
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found"));

        if (booking.getRenter() == null || !booking.getRenter().getId().equals(currentUser.getId())) {
            throw new ForbiddenOperationException("You are not authorized to verify this booking payment");
        }

        Payment payment = paymentRepository.findByBookingId(booking.getId())
                .orElseThrow(() -> new BadRequestException("No payment order exists for this booking."));

        if (!request.getRazorpayOrderId().equals(payment.getRazorpayOrderId())) {
            throw new BadRequestException("Payment order does not belong to this booking.");
        }

        // Idempotency: If payment was already verified for this exact payment ID, return success without duplicate side-effects
        if (payment.getStatus() == PaymentStatus.PAID || payment.getStatus() == PaymentStatus.SUCCESS) {
            if (!request.getRazorpayPaymentId().equals(payment.getProviderTransactionId())) {
                throw new BadRequestException("Booking has already been paid with a different payment.");
            }
            return new VerifyPaymentResponse(true, "Payment was already verified.",
                    payment.getProviderTransactionId(), payment.getRazorpayOrderId(), booking.getId());
        }

        // Prevent payment for cancelled, rejected, or completed bookings
        if (booking.getStatus() != BookingStatus.PENDING_PAYMENT) {
            throw new BadRequestException("Booking is no longer eligible for payment (current status: " + booking.getStatus() + ").");
        }

        log.info("Payment signature verified successfully for order: {}, payment: {}",
                request.getRazorpayOrderId(), request.getRazorpayPaymentId());

        payment.setStatus(PaymentStatus.PAID);
        payment.setProviderTransactionId(request.getRazorpayPaymentId());
        paymentRepository.save(payment);

        // Advance booking status from PENDING_PAYMENT to PENDING (Awaiting Owner Approval)
        booking.setStatus(BookingStatus.PENDING);
        bookingRepository.save(booking);

        // Send confirmation emails ONLY after payment verification
        sendPaymentVerifiedEmails(booking, payment);

        return new VerifyPaymentResponse(
                true,
                "Payment verified and captured successfully.",
                request.getRazorpayPaymentId(),
                request.getRazorpayOrderId(),
                request.getBookingId()
        );
    }

    /**
     * Webhook verification for reliable asynchronous reconciliation
     */
    @Transactional
    public void processWebhook(String rawPayload, String signature) {
        if (signature == null || signature.isBlank()) {
            throw new BadRequestException("Missing X-Razorpay-Signature header.");
        }

        String webhookSecret = razorpayConfig.getWebhookSecret();
        if (webhookSecret == null || webhookSecret.isBlank()) {
            webhookSecret = razorpayConfig.getKeySecret();
        }

        String expectedSignature = calculateHmacSha256(rawPayload, webhookSecret);
        if (!MessageDigest.isEqual(expectedSignature.getBytes(StandardCharsets.UTF_8), signature.getBytes(StandardCharsets.UTF_8))) {
            log.warn("Webhook signature mismatch.");
            throw new BadRequestException("Invalid webhook signature.");
        }

        try {
            JsonNode root = objectMapper.readTree(rawPayload);
            String event = root.path("event").asText();
            log.info("Received Razorpay webhook event: {}", event);

            if ("payment.captured".equals(event) || "order.paid".equals(event)) {
                JsonNode paymentNode = root.path("payload").path("payment").path("entity");
                String orderId = paymentNode.path("order_id").asText();
                String paymentId = paymentNode.path("id").asText();

                if (orderId != null && !orderId.isBlank()) {
                    Payment payment = paymentRepository.findByRazorpayOrderId(orderId).orElse(null);
                    if (payment != null) {
                        Booking booking = payment.getBooking();
                        if (booking != null && payment.getStatus() != PaymentStatus.PAID && payment.getStatus() != PaymentStatus.SUCCESS) {
                            if (booking.getStatus() == BookingStatus.PENDING_PAYMENT) {
                                payment.setStatus(PaymentStatus.PAID);
                                payment.setProviderTransactionId(paymentId);
                                paymentRepository.save(payment);

                                booking.setStatus(BookingStatus.PENDING);
                                bookingRepository.save(booking);

                                sendPaymentVerifiedEmails(booking, payment);
                                log.info("Webhook reconciled payment for order: {}, booking: #{}", orderId, booking.getId());
                            }
                        }
                    }
                }
            }
        } catch (Exception e) {
            log.error("Error processing Razorpay webhook payload: {}", e.getMessage(), e);
            throw new BadRequestException("Failed to process webhook: " + e.getMessage());
        }
    }

    @Transactional(readOnly = true)
    public PaymentStatusResponse getPaymentStatus(Long bookingId) {
        User currentUser = currentUserService.getCurrentUser();
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found"));

        boolean isRenter = booking.getRenter() != null && booking.getRenter().getId().equals(currentUser.getId());
        boolean isOwner = booking.getEquipment() != null
                && booking.getEquipment().getOwner() != null
                && booking.getEquipment().getOwner().getId().equals(currentUser.getId());
        boolean isAdmin = currentUser.getRole() == UserRole.ADMIN;

        if (!isRenter && !isOwner && !isAdmin) {
            throw new ForbiddenOperationException("You are not authorized to view this payment");
        }

        Payment payment = paymentRepository.findByBookingId(bookingId).orElse(null);
        return new PaymentStatusResponse(
                bookingId,
                booking.getStatus(),
                payment != null ? payment.getStatus() : PaymentStatus.PENDING,
                payment != null ? payment.getRazorpayOrderId() : null,
                payment != null ? payment.getProviderTransactionId() : null);
    }

    private void sendPaymentVerifiedEmails(Booking booking, Payment payment) {
        // 1. Email to Equipment Owner (notifying of paid rental request awaiting approval)
        if (booking.getEquipment() != null && booking.getEquipment().getOwner() != null) {
            EmailEvent ownerEmail = new EmailEvent();
            ownerEmail.setTo(booking.getEquipment().getOwner().getEmail());
            ownerEmail.setSubject("New Paid Booking Request - " + booking.getEquipment().getName());
            ownerEmail.setBody("Hello " + booking.getEquipment().getOwner().getFullName() + ",\n\n"
                    + "A renter has completed payment for your equipment rental.\n"
                    + "Booking ID: " + booking.getId() + "\n"
                    + "Equipment: " + booking.getEquipment().getName() + "\n"
                    + "Rental Period: " + booking.getStartDate() + " to " + booking.getEndDate() + "\n"
                    + "Total Amount: ₹" + booking.getTotalAmount() + "\n"
                    + "Razorpay Payment ID: " + payment.getProviderTransactionId() + "\n\n"
                    + "Please log in to your Fleet Owner Hub to review and approve or reject this booking request.");
            emailProducer.sendMail(ownerEmail);
        }

        // 2. Email to Renter (confirming payment success, informing them of pending owner review)
        if (booking.getRenter() != null) {
            EmailEvent renterEmail = new EmailEvent();
            renterEmail.setTo(booking.getRenter().getEmail());
            renterEmail.setSubject("Payment Received - Equipment Booking Awaiting Owner Approval");
            renterEmail.setBody("Hello " + booking.getRenter().getFullName() + ",\n\n"
                    + "We have received your payment of ₹" + booking.getTotalAmount() + " for Booking #" + booking.getId() + ".\n"
                    + "Equipment: " + booking.getEquipment().getName() + "\n"
                    + "Rental Period: " + booking.getStartDate() + " to " + booking.getEndDate() + "\n"
                    + "Payment Reference: " + payment.getProviderTransactionId() + "\n\n"
                    + "Your reservation request is now awaiting review and approval from the equipment owner. "
                    + "You will receive another notification once the owner confirms or updates your reservation.");
            emailProducer.sendMail(renterEmail);
        }
    }

    private String calculateHmacSha256(String data, String secret) {
        try {
            Mac mac = Mac.getInstance(HMAC_SHA256);
            SecretKeySpec secretKeySpec = new SecretKeySpec(
                    secret.getBytes(StandardCharsets.UTF_8), HMAC_SHA256);
            mac.init(secretKeySpec);
            byte[] rawHmac = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
            return bytesToHex(rawHmac);
        } catch (Exception e) {
            throw new RuntimeException("Failed to calculate HMAC-SHA256 signature", e);
        }
    }

    private String bytesToHex(byte[] bytes) {
        StringBuilder hexString = new StringBuilder();
        for (byte b : bytes) {
            String hex = Integer.toHexString(0xff & b);
            if (hex.length() == 1) {
                hexString.append('0');
            }
            hexString.append(hex);
        }
        return hexString.toString();
    }

    private String getBasicAuthHeader() {
        String credentials = razorpayConfig.getKeyId() + ":" + razorpayConfig.getKeySecret();
        String encoded = Base64.getEncoder().encodeToString(credentials.getBytes(StandardCharsets.UTF_8));
        return "Basic " + encoded;
    }
}
