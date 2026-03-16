package com.akash.uberinspiredcabservice.dto.response;

import com.akash.uberinspiredcabservice.enums.RideStatus;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
public class RideResponse {
    private Long id;
    private Long userId;
    private String userName;
    private Long driverId;
    private String driverName;
    private String driverPhone;
    private String vehicleNumber;
    private String vehicleModel;
    private String pickupAddress;
    private Double pickupLatitude;
    private Double pickupLongitude;
    private String destinationAddress;
    private Double destinationLatitude;
    private Double destinationLongitude;
    private BigDecimal distanceKm;
    private BigDecimal durationMinutes;
    private BigDecimal estimatedFare;
    private BigDecimal finalFare;
    private BigDecimal surgeMultiplier;
    private RideStatus status;
    private LocalDateTime requestedAt;
    private LocalDateTime acceptedAt;
    private LocalDateTime startedAt;
    private LocalDateTime completedAt;
    private LocalDateTime paidAt;
    private String cancellationReason;
}
