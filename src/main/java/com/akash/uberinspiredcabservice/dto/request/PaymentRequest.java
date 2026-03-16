package com.akash.uberinspiredcabservice.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class PaymentRequest {

    @NotNull(message = "Ride ID is required")
    private Long rideId;

    private String paymentMethodId;
}
