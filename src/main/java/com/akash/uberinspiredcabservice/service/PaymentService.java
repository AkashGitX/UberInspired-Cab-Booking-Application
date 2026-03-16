package com.akash.uberinspiredcabservice.service;

import com.stripe.exception.StripeException;
import com.stripe.model.PaymentIntent;
import com.stripe.param.PaymentIntentCreateParams;
import com.akash.uberinspiredcabservice.dto.request.PaymentRequest;
import com.akash.uberinspiredcabservice.dto.response.PaymentResponse;
import com.akash.uberinspiredcabservice.entity.Driver;
import com.akash.uberinspiredcabservice.entity.Payment;
import com.akash.uberinspiredcabservice.entity.Ride;
import com.akash.uberinspiredcabservice.entity.User;
import com.akash.uberinspiredcabservice.enums.DriverStatus;
import com.akash.uberinspiredcabservice.enums.PaymentStatus;
import com.akash.uberinspiredcabservice.enums.RideStatus;
import com.akash.uberinspiredcabservice.exception.BusinessException;
import com.akash.uberinspiredcabservice.exception.PaymentException;
import com.akash.uberinspiredcabservice.exception.ResourceNotFoundException;
import com.akash.uberinspiredcabservice.repository.DriverRepository;
import com.akash.uberinspiredcabservice.repository.PaymentRepository;
import com.akash.uberinspiredcabservice.repository.RideRepository;
import com.akash.uberinspiredcabservice.repository.UserRepository;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class PaymentService {

    private static final Logger logger = LogManager.getLogger(PaymentService.class);
    private static final BigDecimal PLATFORM_FEE_PERCENT = new BigDecimal("0.20"); // 20% platform fee

    private final PaymentRepository paymentRepository;
    private final RideRepository rideRepository;
    private final UserRepository userRepository;
    private final DriverRepository driverRepository;

    public PaymentService(PaymentRepository paymentRepository,
                          RideRepository rideRepository,
                          UserRepository userRepository,
                          DriverRepository driverRepository) {
        this.paymentRepository = paymentRepository;
        this.rideRepository = rideRepository;
        this.userRepository = userRepository;
        this.driverRepository = driverRepository;
    }

    @Transactional
    public PaymentResponse initiatePayment(String userEmail, PaymentRequest request) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + userEmail));

        Ride ride = rideRepository.findById(request.getRideId())
                .orElseThrow(() -> new ResourceNotFoundException("Ride", request.getRideId()));

        if (!ride.getUser().getId().equals(user.getId())) {
            throw new BusinessException("You can only pay for your own rides.");
        }
        if (ride.getStatus() != RideStatus.COMPLETED) {
            throw new BusinessException("Payment can only be made for completed rides.");
        }
        if (paymentRepository.findByRideId(ride.getId()).isPresent()) {
            throw new BusinessException("Payment has already been processed for this ride.");
        }

        BigDecimal amount = ride.getFinalFare() != null ? ride.getFinalFare() : ride.getEstimatedFare();
        BigDecimal platformFee = amount.multiply(PLATFORM_FEE_PERCENT).setScale(2, RoundingMode.HALF_UP);
        BigDecimal driverEarning = amount.subtract(platformFee).setScale(2, RoundingMode.HALF_UP);

        Payment payment = Payment.builder()
                .ride(ride)
                .user(user)
                .driver(ride.getDriver())
                .amount(amount)
                .currency("usd")
                .status(PaymentStatus.PENDING)
                .platformFee(platformFee)
                .driverEarning(driverEarning)
                .build();

        // Stripe Payment Intent
        try {
            long amountInCents = amount.multiply(BigDecimal.valueOf(100)).longValue();
            PaymentIntentCreateParams params = PaymentIntentCreateParams.builder()
                    .setAmount(amountInCents)
                    .setCurrency("usd")
                    .setDescription("UberInspired Cab Service - Ride #" + ride.getId())
                    .putMetadata("rideId", String.valueOf(ride.getId()))
                    .putMetadata("userId", String.valueOf(user.getId()))
                    .setAutomaticPaymentMethods(
                            PaymentIntentCreateParams.AutomaticPaymentMethods.builder()
                                    .setEnabled(true)
                                    .build()
                    )
                    .build();

            PaymentIntent intent = PaymentIntent.create(params);
            payment.setStripePaymentIntentId(intent.getId());
            payment.setStripeClientSecret(intent.getClientSecret());
            payment.setStatus(PaymentStatus.PROCESSING);

            logger.info("Stripe PaymentIntent created: {} for ride {}", intent.getId(), ride.getId());
        } catch (StripeException ex) {
            logger.error("Stripe error for ride {}: {}", ride.getId(), ex.getMessage());
            payment.setStatus(PaymentStatus.PENDING);
            payment.setFailureReason("Stripe not configured — using demo mode");
        }

        payment = paymentRepository.save(payment);
        return toPaymentResponse(payment);
    }

    @Transactional
    public PaymentResponse confirmPayment(String paymentIntentId) {
        Payment payment = paymentRepository.findByStripePaymentIntentId(paymentIntentId)
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found for intent: " + paymentIntentId));

        payment.setStatus(PaymentStatus.COMPLETED);

        Ride ride = payment.getRide();
        ride.setStatus(RideStatus.PAID);
        ride.setPaidAt(LocalDateTime.now());
        rideRepository.save(ride);

        Driver driver = ride.getDriver();
        if (driver != null) {
            driver.setTotalEarnings(driver.getTotalEarnings().add(payment.getDriverEarning()));
            driver.setStatus(DriverStatus.ONLINE);
            driverRepository.save(driver);
        }

        paymentRepository.save(payment);
        logger.info("Payment confirmed for ride {}", ride.getId());
        return toPaymentResponse(payment);
    }

    @Transactional
    public PaymentResponse markPaymentComplete(Long rideId) {
        Ride ride = rideRepository.findById(rideId)
                .orElseThrow(() -> new ResourceNotFoundException("Ride", rideId));

        Payment payment = paymentRepository.findByRideId(rideId)
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found for ride: " + rideId));

        payment.setStatus(PaymentStatus.COMPLETED);
        ride.setStatus(RideStatus.PAID);
        ride.setPaidAt(LocalDateTime.now());

        Driver driver = ride.getDriver();
        if (driver != null) {
            driver.setTotalEarnings(driver.getTotalEarnings().add(payment.getDriverEarning()));
            driver.setStatus(DriverStatus.ONLINE);
            driverRepository.save(driver);
        }

        rideRepository.save(ride);
        paymentRepository.save(payment);
        return toPaymentResponse(payment);
    }

    public List<PaymentResponse> getUserPaymentHistory(Long userId) {
        return paymentRepository.findByUserIdOrderByCreatedAtDesc(userId)
                .stream().map(this::toPaymentResponse).collect(Collectors.toList());
    }

    public List<PaymentResponse> getDriverPaymentHistory(Long driverId) {
        return paymentRepository.findByDriverIdOrderByCreatedAtDesc(driverId)
                .stream().map(this::toPaymentResponse).collect(Collectors.toList());
    }

    private PaymentResponse toPaymentResponse(Payment payment) {
        return PaymentResponse.builder()
                .id(payment.getId())
                .rideId(payment.getRide().getId())
                .amount(payment.getAmount())
                .currency(payment.getCurrency())
                .status(payment.getStatus())
                .stripePaymentIntentId(payment.getStripePaymentIntentId())
                .stripeClientSecret(payment.getStripeClientSecret())
                .receiptUrl(payment.getReceiptUrl())
                .platformFee(payment.getPlatformFee())
                .driverEarning(payment.getDriverEarning())
                .createdAt(payment.getCreatedAt())
                .build();
    }
}
