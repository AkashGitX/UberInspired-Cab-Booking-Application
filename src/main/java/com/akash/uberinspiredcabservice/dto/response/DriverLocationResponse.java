package com.akash.uberinspiredcabservice.dto.response;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class DriverLocationResponse {
    private Long driverId;
    private String driverName;
    private String vehicleNumber;
    private String vehicleType;
    private Double latitude;
    private Double longitude;
    private Double rating;
    private Double distanceKm;
}
