package com.akash.uberinspiredcabservice.repository;

import com.akash.uberinspiredcabservice.entity.Payment;
import com.akash.uberinspiredcabservice.enums.PaymentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PaymentRepository extends JpaRepository<Payment, Long> {

    Optional<Payment> findByRideId(Long rideId);

    Optional<Payment> findByStripePaymentIntentId(String paymentIntentId);

    List<Payment> findByUserIdOrderByCreatedAtDesc(Long userId);

    List<Payment> findByDriverIdOrderByCreatedAtDesc(Long driverId);

    List<Payment> findByStatus(PaymentStatus status);
}
