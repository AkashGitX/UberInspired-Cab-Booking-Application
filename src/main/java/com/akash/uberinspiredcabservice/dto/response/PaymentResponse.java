package com.akash.uberinspiredcabservice.dto.response;

import com.akash.uberinspiredcabservice.enums.PaymentStatus;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
public class PaymentResponse {
    private Long id;
    private Long rideId;
    private BigDecimal amount;
    private String currency;
    private PaymentStatus status;
    private String stripePaymentIntentId;
    private String stripeClientSecret;
    private String receiptUrl;
    private BigDecimal platformFee;
    private BigDecimal driverEarning;
    private LocalDateTime createdAt;
}
