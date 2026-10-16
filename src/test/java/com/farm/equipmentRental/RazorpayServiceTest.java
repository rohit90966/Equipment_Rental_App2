package com.farm.equipmentRental;

import com.farm.equipmentRental.config.RazorpayConfig;
import com.farm.equipmentRental.dto.CreateOrderRequest;
import com.farm.equipmentRental.dto.VerifyPaymentRequest;
import com.farm.equipmentRental.dto.VerifyPaymentResponse;
import com.farm.equipmentRental.entity.Booking;
import com.farm.equipmentRental.entity.Equipment;
import com.farm.equipmentRental.entity.Payment;
import com.farm.equipmentRental.entity.User;
import com.farm.equipmentRental.entity.enums.BookingStatus;
import com.farm.equipmentRental.entity.enums.PaymentStatus;
import com.farm.equipmentRental.exception.BadRequestException;
import com.farm.equipmentRental.exception.ForbiddenOperationException;
import com.farm.equipmentRental.kafka.EmailProducer;
import com.farm.equipmentRental.repository.BookingRepository;
import com.farm.equipmentRental.repository.PaymentRepository;
import com.farm.equipmentRental.service.CurrentUserService;
import com.farm.equipmentRental.service.RazorpayService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RazorpayServiceTest {

    @Mock
    private PaymentRepository paymentRepository;
    @Mock
    private BookingRepository bookingRepository;
    @Mock
    private CurrentUserService currentUserService;
    @Mock
    private EmailProducer emailProducer;

    private RazorpayService razorpayService;
    private User renter;
    private User otherRenter;
    private User owner;
    private Booking booking;
    private Payment payment;

    @BeforeEach
    void setUp() {
        razorpayService = new RazorpayService(
                new RazorpayConfig("rzp_test_key", "test_secret", "webhook_secret"),
                paymentRepository,
                bookingRepository,
                currentUserService,
                emailProducer);

        renter = new User();
        renter.setId(2L);
        renter.setEmail("renter@example.com");
        renter.setFullName("Renter Bob");

        otherRenter = new User();
        otherRenter.setId(99L);
        otherRenter.setEmail("other@example.com");
        otherRenter.setFullName("Other User");

        owner = new User();
        owner.setId(1L);
        owner.setEmail("owner@example.com");
        owner.setFullName("Owner John");

        Equipment equipment = new Equipment();
        equipment.setId(10L);
        equipment.setName("Tractor");
        equipment.setOwner(owner);

        booking = new Booking();
        booking.setId(100L);
        booking.setRenter(renter);
        booking.setEquipment(equipment);
        booking.setTotalAmount(new BigDecimal("3000.00"));
        booking.setStatus(BookingStatus.PENDING_PAYMENT);

        payment = new Payment();
        payment.setBooking(booking);
        payment.setStatus(PaymentStatus.PENDING);
        payment.setRazorpayOrderId("order_123");

        lenient().when(currentUserService.getCurrentUser()).thenReturn(renter);
        lenient().when(bookingRepository.findById(100L)).thenReturn(Optional.of(booking));
        lenient().when(paymentRepository.findByBookingId(100L)).thenReturn(Optional.of(payment));
    }

    @Test
    void validPaymentVerification_MarksPaidAndAdvancesBooking() throws Exception {
        String signature = hmac("order_123|pay_123", "test_secret");
        VerifyPaymentRequest request = new VerifyPaymentRequest("order_123", "pay_123", signature, 100L);

        VerifyPaymentResponse response = razorpayService.verifyPayment(request);

        assertTrue(response.isSuccess());
        assertEquals("pay_123", response.getPaymentId());
        assertEquals(PaymentStatus.PAID, payment.getStatus());
        assertEquals("pay_123", payment.getProviderTransactionId());
        assertEquals(BookingStatus.PENDING, booking.getStatus());
        verify(paymentRepository, times(1)).save(payment);
        verify(bookingRepository, times(1)).save(booking);
        // Emits emails for owner and renter
        verify(emailProducer, times(2)).sendMail(any());
    }

    @Test
    void invalidSignature_NeverMarksPaymentPaid_NoEmails() {
        VerifyPaymentRequest request = new VerifyPaymentRequest("order_123", "pay_123", "invalid_sig", 100L);

        assertThrows(BadRequestException.class, () -> razorpayService.verifyPayment(request));

        assertEquals(PaymentStatus.PENDING, payment.getStatus());
        assertEquals(BookingStatus.PENDING_PAYMENT, booking.getStatus());
        verify(paymentRepository, never()).save(any());
        verifyNoInteractions(emailProducer);
    }

    @Test
    void repeatedVerification_IsIdempotent_DoesNotDuplicateEmails() throws Exception {
        String signature = hmac("order_123|pay_123", "test_secret");
        VerifyPaymentRequest request = new VerifyPaymentRequest("order_123", "pay_123", signature, 100L);

        VerifyPaymentResponse first = razorpayService.verifyPayment(request);
        VerifyPaymentResponse second = razorpayService.verifyPayment(request);

        assertTrue(first.isSuccess());
        assertTrue(second.isSuccess());
        assertEquals(PaymentStatus.PAID, payment.getStatus());
        assertEquals(BookingStatus.PENDING, booking.getStatus());
        // Saved once, 2 emails sent on initial verification, 0 extra on second
        verify(paymentRepository, times(1)).save(payment);
        verify(emailProducer, times(2)).sendMail(any());
    }

    @Test
    void verifyPayment_ByDifferentRenter_ThrowsForbidden() throws Exception {
        String signature = hmac("order_123|pay_123", "test_secret");
        VerifyPaymentRequest request = new VerifyPaymentRequest("order_123", "pay_123", signature, 100L);

        when(currentUserService.getCurrentUser()).thenReturn(otherRenter);

        assertThrows(ForbiddenOperationException.class, () -> razorpayService.verifyPayment(request));

        assertEquals(PaymentStatus.PENDING, payment.getStatus());
        verifyNoInteractions(emailProducer);
    }

    @Test
    void createOrder_ByDifferentRenter_ThrowsForbidden() {
        CreateOrderRequest request = new CreateOrderRequest();
        request.setBookingId(100L);

        when(currentUserService.getCurrentUser()).thenReturn(otherRenter);

        assertThrows(ForbiddenOperationException.class, () -> razorpayService.createOrder(request));
    }

    @Test
    void verifyPayment_WhenBookingCancelled_ThrowsBadRequest() throws Exception {
        booking.setStatus(BookingStatus.CANCELLED);
        String signature = hmac("order_123|pay_123", "test_secret");
        VerifyPaymentRequest request = new VerifyPaymentRequest("order_123", "pay_123", signature, 100L);

        assertThrows(BadRequestException.class, () -> razorpayService.verifyPayment(request));

        assertEquals(PaymentStatus.PENDING, payment.getStatus());
        verifyNoInteractions(emailProducer);
    }

    @Test
    void webhook_ValidSignature_ReconcilesPaymentAndBooking() throws Exception {
        String payload = """
                {
                    "event": "payment.captured",
                    "payload": {
                        "payment": {
                            "entity": {
                                "id": "pay_hook_123",
                                "order_id": "order_123"
                            }
                        }
                    }
                }
                """;
        String signature = hmac(payload, "webhook_secret");
        when(paymentRepository.findByRazorpayOrderId("order_123")).thenReturn(Optional.of(payment));

        razorpayService.processWebhook(payload, signature);

        assertEquals(PaymentStatus.PAID, payment.getStatus());
        assertEquals("pay_hook_123", payment.getProviderTransactionId());
        assertEquals(BookingStatus.PENDING, booking.getStatus());
        verify(emailProducer, times(2)).sendMail(any());
    }

    @Test
    void webhook_InvalidSignature_ThrowsBadRequest() {
        String payload = "{\"event\":\"payment.captured\"}";
        assertThrows(BadRequestException.class, () -> razorpayService.processWebhook(payload, "wrong_sig"));
        verifyNoInteractions(emailProducer);
    }

    private String hmac(String value, String secret) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        byte[] bytes = mac.doFinal(value.getBytes(StandardCharsets.UTF_8));
        StringBuilder result = new StringBuilder();
        for (byte valueByte : bytes) {
            result.append(String.format("%02x", valueByte));
        }
        return result.toString();
    }
}
