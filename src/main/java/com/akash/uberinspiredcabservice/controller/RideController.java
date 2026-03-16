package com.akash.uberinspiredcabservice.controller;

import com.akash.uberinspiredcabservice.dto.request.BookRideRequest;
import com.akash.uberinspiredcabservice.dto.response.ApiResponse;
import com.akash.uberinspiredcabservice.dto.response.DriverLocationResponse;
import com.akash.uberinspiredcabservice.dto.response.RideResponse;
import com.akash.uberinspiredcabservice.enums.RideStatus;
import com.akash.uberinspiredcabservice.service.DriverLocationService;
import com.akash.uberinspiredcabservice.service.DriverService;
import com.akash.uberinspiredcabservice.service.RideService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/rides")
public class RideController {

    private final RideService rideService;
    private final DriverLocationService driverLocationService;
    private final DriverService driverService;

    public RideController(RideService rideService,
                          DriverLocationService driverLocationService,
                          DriverService driverService) {
        this.rideService = rideService;
        this.driverLocationService = driverLocationService;
        this.driverService = driverService;
    }

    @GetMapping("/nearby-drivers")
    @PreAuthorize("hasRole('USER')")
    public ResponseEntity<ApiResponse<List<DriverLocationResponse>>> getNearbyDrivers(
            @RequestParam Double latitude,
            @RequestParam Double longitude) {
        List<DriverLocationResponse> drivers = driverLocationService.getNearbyDrivers(latitude, longitude);
        return ResponseEntity.ok(ApiResponse.success(drivers, drivers.size() + " drivers found nearby"));
    }

    @PostMapping("/book")
    @PreAuthorize("hasRole('USER')")
    public ResponseEntity<ApiResponse<RideResponse>> bookRide(
            @AuthenticationPrincipal UserDetails userDetails,
            @Valid @RequestBody BookRideRequest request) {
        RideResponse ride = rideService.bookRide(userDetails.getUsername(), request);
        return ResponseEntity.ok(ApiResponse.success(ride, "Ride booked successfully. Waiting for driver confirmation."));
    }

    @GetMapping("/{rideId}")
    public ResponseEntity<ApiResponse<RideResponse>> getRide(@PathVariable Long rideId) {
        return ResponseEntity.ok(ApiResponse.success(rideService.getRideById(rideId), "Ride details fetched"));
    }

    @PostMapping("/{rideId}/cancel")
    @PreAuthorize("hasRole('USER')")
    public ResponseEntity<ApiResponse<RideResponse>> cancelRide(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable Long rideId,
            @RequestBody(required = false) Map<String, String> body) {
        String reason = body != null ? body.get("reason") : null;
        RideResponse ride = rideService.cancelRide(userDetails.getUsername(), rideId, reason);
        return ResponseEntity.ok(ApiResponse.success(ride, "Ride cancelled successfully"));
    }

    // ===== DRIVER ACTIONS =====

    @PostMapping("/{rideId}/accept")
    @PreAuthorize("hasRole('DRIVER')")
    public ResponseEntity<ApiResponse<RideResponse>> acceptRide(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable Long rideId) {
        Long driverId = driverService.getDriverByEmail(userDetails.getUsername()).getId();
        RideResponse ride = rideService.acceptRide(driverId, rideId);
        return ResponseEntity.ok(ApiResponse.success(ride, "Ride accepted"));
    }

    @PostMapping("/{rideId}/reject")
    @PreAuthorize("hasRole('DRIVER')")
    public ResponseEntity<ApiResponse<RideResponse>> rejectRide(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable Long rideId) {
        Long driverId = driverService.getDriverByEmail(userDetails.getUsername()).getId();
        RideResponse ride = rideService.rejectRide(driverId, rideId);
        return ResponseEntity.ok(ApiResponse.success(ride, "Ride rejected"));
    }

    @PostMapping("/{rideId}/status")
    @PreAuthorize("hasRole('DRIVER')")
    public ResponseEntity<ApiResponse<RideResponse>> updateStatus(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable Long rideId,
            @RequestBody Map<String, String> body) {
        Long driverId = driverService.getDriverByEmail(userDetails.getUsername()).getId();
        RideStatus newStatus = RideStatus.valueOf(body.get("status"));
        RideResponse ride = rideService.updateRideStatus(driverId, rideId, newStatus);
        return ResponseEntity.ok(ApiResponse.success(ride, "Ride status updated to " + newStatus));
    }
}
