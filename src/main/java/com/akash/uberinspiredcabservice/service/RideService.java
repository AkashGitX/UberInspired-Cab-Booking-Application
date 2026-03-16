package com.akash.uberinspiredcabservice.service;

import com.akash.uberinspiredcabservice.dto.request.BookRideRequest;
import com.akash.uberinspiredcabservice.dto.response.RideResponse;
import com.akash.uberinspiredcabservice.entity.Driver;
import com.akash.uberinspiredcabservice.entity.Ride;
import com.akash.uberinspiredcabservice.entity.User;
import com.akash.uberinspiredcabservice.enums.DriverStatus;
import com.akash.uberinspiredcabservice.enums.RideStatus;
import com.akash.uberinspiredcabservice.exception.BusinessException;
import com.akash.uberinspiredcabservice.exception.ResourceNotFoundException;
import com.akash.uberinspiredcabservice.repository.DriverRepository;
import com.akash.uberinspiredcabservice.repository.RideRepository;
import com.akash.uberinspiredcabservice.repository.UserRepository;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class RideService {

    private static final Logger logger = LogManager.getLogger(RideService.class);

    private final RideRepository rideRepository;
    private final UserRepository userRepository;
    private final DriverRepository driverRepository;
    private final DriverLocationService driverLocationService;

    @Value("${app.ride.base-fare:2.50}")
    private BigDecimal baseFare;

    @Value("${app.ride.per-km-rate:1.20}")
    private BigDecimal perKmRate;

    @Value("${app.ride.per-min-rate:0.25}")
    private BigDecimal perMinRate;

    @Value("${app.ride.surge-multiplier:1.5}")
    private BigDecimal surgeMultiplier;

    @Value("${app.ride.search-radius-km:10.0}")
    private Double searchRadiusKm;

    public RideService(RideRepository rideRepository,
                       UserRepository userRepository,
                       DriverRepository driverRepository,
                       DriverLocationService driverLocationService) {
        this.rideRepository = rideRepository;
        this.userRepository = userRepository;
        this.driverRepository = driverRepository;
        this.driverLocationService = driverLocationService;
    }

    @Transactional
    public RideResponse bookRide(String userEmail, BookRideRequest request) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + userEmail));

        // Check user has no active ride
        var activeRide = rideRepository.findByUserIdAndStatusIn(user.getId(),
                List.of(RideStatus.REQUESTED, RideStatus.ACCEPTED, RideStatus.ARRIVING, RideStatus.STARTED));
        if (activeRide.isPresent()) {
            throw new BusinessException("You already have an active ride. Please complete or cancel it first.");
        }

        // Calculate distance and fare
        double distKm = haversineDistanceKm(
                request.getPickupLatitude(), request.getPickupLongitude(),
                request.getDestinationLatitude(), request.getDestinationLongitude());
        double estimatedMinutes = distKm * 2.5; // ~24 km/h avg speed

        BigDecimal distance = BigDecimal.valueOf(distKm).setScale(2, RoundingMode.HALF_UP);
        BigDecimal duration = BigDecimal.valueOf(estimatedMinutes).setScale(2, RoundingMode.HALF_UP);

        // Check surge (if hour is 8-9am or 5-7pm — peak hours)
        int hour = LocalDateTime.now().getHour();
        boolean isSurge = (hour >= 8 && hour <= 9) || (hour >= 17 && hour <= 19);
        BigDecimal surge = isSurge ? surgeMultiplier : BigDecimal.ONE;

        BigDecimal estimatedFare = baseFare
                .add(perKmRate.multiply(distance))
                .add(perMinRate.multiply(duration))
                .multiply(surge)
                .setScale(2, RoundingMode.HALF_UP);

        // Find nearest driver using PostGIS/Haversine + Redis cache
        List<Driver> nearbyDrivers = driverRepository.findNearestAvailableDrivers(
                request.getPickupLatitude(), request.getPickupLongitude(),
                searchRadiusKm * 1000, 1);

        if (nearbyDrivers.isEmpty()) {
            // Fallback to Haversine
            nearbyDrivers = driverRepository.findNearestDriversHaversine(
                    request.getPickupLatitude(), request.getPickupLongitude(),
                    searchRadiusKm, 1);
        }

        if (nearbyDrivers.isEmpty()) {
            throw new BusinessException("No drivers available near your location right now. Please try again.");
        }

        Driver assignedDriver = nearbyDrivers.get(0);

        // Build ride
        Ride ride = Ride.builder()
                .user(user)
                .driver(assignedDriver)
                .pickupAddress(request.getPickupAddress())
                .pickupLatitude(request.getPickupLatitude())
                .pickupLongitude(request.getPickupLongitude())
                .destinationAddress(request.getDestinationAddress())
                .destinationLatitude(request.getDestinationLatitude())
                .destinationLongitude(request.getDestinationLongitude())
                .distanceKm(distance)
                .durationMinutes(duration)
                .estimatedFare(estimatedFare)
                .surgeMultiplier(surge)
                .status(RideStatus.REQUESTED)
                .requestedAt(LocalDateTime.now())
                .build();

        ride = rideRepository.save(ride);
        logger.info("Ride {} booked by user {} assigned to driver {}", ride.getId(), user.getEmail(), assignedDriver.getEmail());

        return toRideResponse(ride);
    }

    @Transactional
    public RideResponse acceptRide(Long driverId, Long rideId) {
        Driver driver = driverRepository.findById(driverId)
                .orElseThrow(() -> new ResourceNotFoundException("Driver", driverId));
        Ride ride = rideRepository.findById(rideId)
                .orElseThrow(() -> new ResourceNotFoundException("Ride", rideId));

        if (ride.getStatus() != RideStatus.REQUESTED) {
            throw new BusinessException("Ride is no longer available for acceptance.");
        }
        if (!ride.getDriver().getId().equals(driverId)) {
            throw new BusinessException("This ride is not assigned to you.");
        }

        ride.setStatus(RideStatus.ACCEPTED);
        ride.setAcceptedAt(LocalDateTime.now());
        driver.setStatus(DriverStatus.ON_TRIP);

        driverRepository.save(driver);
        rideRepository.save(ride);

        logger.info("Ride {} accepted by driver {}", rideId, driverId);
        return toRideResponse(ride);
    }

    @Transactional
    public RideResponse rejectRide(Long driverId, Long rideId) {
        Ride ride = rideRepository.findById(rideId)
                .orElseThrow(() -> new ResourceNotFoundException("Ride", rideId));

        if (ride.getStatus() != RideStatus.REQUESTED) {
            throw new BusinessException("Ride cannot be rejected at this stage.");
        }

        ride.setStatus(RideStatus.CANCELLED);
        ride.setCancellationReason("Driver rejected the ride");
        ride.setCancelledBy("DRIVER:" + driverId);
        rideRepository.save(ride);

        logger.info("Ride {} rejected by driver {}", rideId, driverId);
        return toRideResponse(ride);
    }

    @Transactional
    public RideResponse updateRideStatus(Long driverId, Long rideId, RideStatus newStatus) {
        Ride ride = rideRepository.findById(rideId)
                .orElseThrow(() -> new ResourceNotFoundException("Ride", rideId));

        validateStatusTransition(ride.getStatus(), newStatus);

        ride.setStatus(newStatus);
        switch (newStatus) {
            case ARRIVING -> ride.setArrivingAt(LocalDateTime.now());
            case STARTED -> ride.setStartedAt(LocalDateTime.now());
            case COMPLETED -> {
                ride.setCompletedAt(LocalDateTime.now());
                ride.setFinalFare(ride.getEstimatedFare());
                Driver driver = ride.getDriver();
                driver.setTotalTrips(driver.getTotalTrips() + 1);
                driverRepository.save(driver);
            }
            default -> {}
        }

        rideRepository.save(ride);
        logger.info("Ride {} status updated to {} by driver {}", rideId, newStatus, driverId);
        return toRideResponse(ride);
    }

    @Transactional
    public RideResponse cancelRide(String userEmail, Long rideId, String reason) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + userEmail));
        Ride ride = rideRepository.findById(rideId)
                .orElseThrow(() -> new ResourceNotFoundException("Ride", rideId));

        if (!ride.getUser().getId().equals(user.getId())) {
            throw new BusinessException("You can only cancel your own rides.");
        }
        if (ride.getStatus() == RideStatus.STARTED || ride.getStatus() == RideStatus.COMPLETED || ride.getStatus() == RideStatus.PAID) {
            throw new BusinessException("Cannot cancel a ride that has already started or completed.");
        }

        ride.setStatus(RideStatus.CANCELLED);
        ride.setCancellationReason(reason != null ? reason : "Cancelled by user");
        ride.setCancelledBy("USER:" + user.getId());

        if (ride.getDriver() != null) {
            Driver driver = ride.getDriver();
            if (driver.getStatus() == DriverStatus.ON_TRIP) {
                driver.setStatus(DriverStatus.ONLINE);
                driverRepository.save(driver);
            }
        }

        rideRepository.save(ride);
        logger.info("Ride {} cancelled by user {}", rideId, userEmail);
        return toRideResponse(ride);
    }

    public List<RideResponse> getUserRideHistory(Long userId) {
        return rideRepository.findByUserIdOrderByCreatedAtDesc(userId)
                .stream().map(this::toRideResponse).collect(Collectors.toList());
    }

    public List<RideResponse> getDriverRideHistory(Long driverId) {
        return rideRepository.findByDriverIdOrderByCreatedAtDesc(driverId)
                .stream().map(this::toRideResponse).collect(Collectors.toList());
    }

    public RideResponse getRideById(Long rideId) {
        return toRideResponse(rideRepository.findById(rideId)
                .orElseThrow(() -> new ResourceNotFoundException("Ride", rideId)));
    }

    private void validateStatusTransition(RideStatus current, RideStatus next) {
        boolean valid = switch (current) {
            case REQUESTED -> next == RideStatus.ACCEPTED || next == RideStatus.CANCELLED;
            case ACCEPTED -> next == RideStatus.ARRIVING || next == RideStatus.CANCELLED;
            case ARRIVING -> next == RideStatus.STARTED;
            case STARTED -> next == RideStatus.COMPLETED;
            case COMPLETED -> next == RideStatus.PAID;
            default -> false;
        };
        if (!valid) {
            throw new BusinessException("Invalid ride status transition: " + current + " → " + next);
        }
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

    public RideResponse toRideResponse(Ride ride) {
        return RideResponse.builder()
                .id(ride.getId())
                .userId(ride.getUser().getId())
                .userName(ride.getUser().getFullName())
                .driverId(ride.getDriver() != null ? ride.getDriver().getId() : null)
                .driverName(ride.getDriver() != null ? ride.getDriver().getFullName() : null)
                .driverPhone(ride.getDriver() != null ? ride.getDriver().getPhone() : null)
                .vehicleNumber(ride.getDriver() != null ? ride.getDriver().getVehicleNumber() : null)
                .vehicleModel(ride.getDriver() != null ? ride.getDriver().getVehicleModel() : null)
                .pickupAddress(ride.getPickupAddress())
                .pickupLatitude(ride.getPickupLatitude())
                .pickupLongitude(ride.getPickupLongitude())
                .destinationAddress(ride.getDestinationAddress())
                .destinationLatitude(ride.getDestinationLatitude())
                .destinationLongitude(ride.getDestinationLongitude())
                .distanceKm(ride.getDistanceKm())
                .durationMinutes(ride.getDurationMinutes())
                .estimatedFare(ride.getEstimatedFare())
                .finalFare(ride.getFinalFare())
                .surgeMultiplier(ride.getSurgeMultiplier())
                .status(ride.getStatus())
                .requestedAt(ride.getRequestedAt())
                .acceptedAt(ride.getAcceptedAt())
                .startedAt(ride.getStartedAt())
                .completedAt(ride.getCompletedAt())
                .paidAt(ride.getPaidAt())
                .cancellationReason(ride.getCancellationReason())
                .build();
    }
}
