package com.akash.uberinspiredcabservice.entity;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.redis.core.RedisHash;
import org.springframework.data.redis.core.TimeToLive;
import org.springframework.data.redis.core.index.Indexed;

import java.io.Serializable;

/**
 * Redis-cached driver location model.
 * Stored in Redis with TTL for real-time availability.
 */
@RedisHash("DriverLocation")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DriverLocation implements Serializable {

    @Id
    private String driverId;

    @Indexed
    private Double latitude;

    @Indexed
    private Double longitude;

    private String driverName;
    private String vehicleNumber;
    private String vehicleType;
    private Double rating;
    private Boolean available;

    @TimeToLive
    private Long ttl;
}
