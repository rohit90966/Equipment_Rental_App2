package com.farm.equipmentRental.repository;

import com.farm.equipmentRental.entity.Payment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface PaymentRepository extends JpaRepository<Payment, Long> {

    Optional<Payment> findByBookingId(Long bookingId);

    Optional<Payment> findByProviderTransactionId(String providerTransactionId);

    Optional<Payment> findByRazorpayOrderId(String razorpayOrderId);
}
