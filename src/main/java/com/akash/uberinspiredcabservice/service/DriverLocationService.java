package com.akash.uberinspiredcabservice.service;

import com.akash.uberinspiredcabservice.dto.response.DriverLocationResponse;
import com.akash.uberinspiredcabservice.entity.Driver;
import com.akash.uberinspiredcabservice.enums.DriverStatus;
import com.akash.uberinspiredcabservice.exception.ResourceNotFoundException;
import com.akash.uberinspiredcabservice.repository.DriverRepository;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Service
public class DriverLocationService {

    private static final Logger logger = LogManager.getLogger(DriverLocationService.class);
    private static final String REDIS_KEY_PREFIX = "driver:location:";

    private final DriverRepository driverRepository;
    private final RedisTemplate<String, Object> redisTemplate;

    @Value("${app.driver.location-ttl-seconds:300}")
    private Long locationTtl;

    @Value("${app.ride.search-radius-km:10.0}")
    private Double searchRadiusKm;

    public DriverLocationService(DriverRepository driverRepository,
                                  RedisTemplate<String, Object> redisTemplate) {
        this.driverRepository = driverRepository;
        this.redisTemplate = redisTemplate;
    }

    @Transactional
    public void updateDriverLocation(Long driverId, Double latitude, Double longitude) {
        Driver driver = driverRepository.findById(driverId)
                .orElseThrow(() -> new ResourceNotFoundException("Driver", driverId));

        // Persist to PostgreSQL (always)
        driver.setCurrentLatitude(latitude);
        driver.setCurrentLongitude(longitude);
        driverRepository.save(driver);

        // Cache to Redis (optional — fails gracefully)
        try {
            String key = REDIS_KEY_PREFIX + driverId;
            String value = String.format("{\"lat\":%s,\"lng\":%s,\"name\":\"%s\",\"vehicle\":\"%s\"}",
                    latitude, longitude, driver.getFullName(), driver.getVehicleNumber());
            redisTemplate.opsForValue().set(key, value, locationTtl, TimeUnit.SECONDS);
            logger.debug("Driver {} location cached in Redis: ({}, {})", driverId, latitude, longitude);
        } catch (Exception ex) {
            logger.warn("Redis unavailable — location saved to DB only: {}", ex.getMessage());
        }
    }

    public List<DriverLocationResponse> getNearbyDrivers(Double latitude, Double longitude) {
        double radiusMeters = searchRadiusKm * 1000;
        List<Driver> nearbyDrivers = new ArrayList<>();

        try {
            // Try PostGIS first
            nearbyDrivers = driverRepository.findNearestAvailableDrivers(
                    latitude, longitude, radiusMeters, 10);
            logger.debug("Found {} nearby drivers via PostGIS", nearbyDrivers.size());
        } catch (Exception ex) {
            // Fallback to Haversine
            logger.warn("PostGIS query failed, falling back to Haversine: {}", ex.getMessage());
            try {
                nearbyDrivers = driverRepository.findNearestDriversHaversine(
                        latitude, longitude, searchRadiusKm, 10);
            } catch (Exception ex2) {
                logger.error("Haversine fallback also failed: {}", ex2.getMessage());
                nearbyDrivers = new ArrayList<>();
            }
        }

        List<DriverLocationResponse> responses = new ArrayList<>();
        for (Driver driver : nearbyDrivers) {
            if (driver.getCurrentLatitude() == null || driver.getCurrentLongitude() == null) continue;
            double distKm = haversineDistanceKm(
                    latitude, longitude,
                    driver.getCurrentLatitude(), driver.getCurrentLongitude());

            responses.add(DriverLocationResponse.builder()
                    .driverId(driver.getId())
                    .driverName(driver.getFullName())
                    .vehicleNumber(driver.getVehicleNumber())
                    .vehicleType(driver.getVehicleType())
                    .latitude(driver.getCurrentLatitude())
                    .longitude(driver.getCurrentLongitude())
                    .rating(driver.getAverageRating().doubleValue())
                    .distanceKm(Math.round(distKm * 100.0) / 100.0)
                    .build());
        }
        return responses;
    }

    private double haversineDistanceKm(double lat1, double lon1, double lat2, double lon2) {
        final int R = 6371;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        return R * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }
}
