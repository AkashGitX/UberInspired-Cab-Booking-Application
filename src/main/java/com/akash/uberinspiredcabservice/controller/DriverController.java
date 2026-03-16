package com.akash.uberinspiredcabservice.controller;

import com.akash.uberinspiredcabservice.dto.request.UpdateLocationRequest;
import com.akash.uberinspiredcabservice.dto.response.ApiResponse;
import com.akash.uberinspiredcabservice.dto.response.PaymentResponse;
import com.akash.uberinspiredcabservice.dto.response.RideResponse;
import com.akash.uberinspiredcabservice.entity.Driver;
import com.akash.uberinspiredcabservice.service.DriverLocationService;
import com.akash.uberinspiredcabservice.service.DriverService;
import com.akash.uberinspiredcabservice.service.PaymentService;
import com.akash.uberinspiredcabservice.service.RideService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@Controller
public class DriverController {

    private final DriverService driverService;
    private final DriverLocationService driverLocationService;
    private final RideService rideService;
    private final PaymentService paymentService;

    public DriverController(DriverService driverService,
                            DriverLocationService driverLocationService,
                            RideService rideService,
                            PaymentService paymentService) {
        this.driverService = driverService;
        this.driverLocationService = driverLocationService;
        this.rideService = rideService;
        this.paymentService = paymentService;
    }

    // ===== THYMELEAF PAGES =====

    @GetMapping("/driver/dashboard")
    @PreAuthorize("hasRole('DRIVER')")
    public String driverDashboard(@AuthenticationPrincipal UserDetails userDetails, Model model) {
        Driver driver = driverService.getDriverByEmail(userDetails.getUsername());
        model.addAttribute("driver", driver);
        model.addAttribute("earnings", driverService.getTotalEarnings(driver.getId()));
        model.addAttribute("totalTrips", driverService.getTotalTrips(driver.getId()));
        return "driver-dashboard";
    }

    @GetMapping("/driver/earnings")
    @PreAuthorize("hasRole('DRIVER')")
    public String earningsDashboard(@AuthenticationPrincipal UserDetails userDetails, Model model) {
        Driver driver = driverService.getDriverByEmail(userDetails.getUsername());
        List<PaymentResponse> payments = paymentService.getDriverPaymentHistory(driver.getId());
        BigDecimal total = driverService.getTotalEarnings(driver.getId());
        model.addAttribute("payments", payments);
        model.addAttribute("totalEarnings", total);
        model.addAttribute("driver", driver);
        return "earnings";
    }

    @GetMapping("/driver/trip-history")
    @PreAuthorize("hasRole('DRIVER')")
    public String tripHistory(@AuthenticationPrincipal UserDetails userDetails, Model model) {
        Driver driver = driverService.getDriverByEmail(userDetails.getUsername());
        List<RideResponse> trips = rideService.getDriverRideHistory(driver.getId());
        model.addAttribute("trips", trips);
        return "driver-trip-history";
    }

    // ===== REST API =====

    @PostMapping("/api/driver/toggle-availability")
    @PreAuthorize("hasRole('DRIVER')")
    @ResponseBody
    public ResponseEntity<ApiResponse<Driver>> toggleAvailability(
            @AuthenticationPrincipal UserDetails userDetails) {
        Driver driver = driverService.getDriverByEmail(userDetails.getUsername());
        Driver updated = driverService.toggleAvailability(driver.getId());
        return ResponseEntity.ok(ApiResponse.success(updated, "Availability toggled to " + updated.getStatus()));
    }

    @PostMapping("/api/driver/location")
    @PreAuthorize("hasRole('DRIVER')")
    @ResponseBody
    public ResponseEntity<ApiResponse<Void>> updateLocation(
            @AuthenticationPrincipal UserDetails userDetails,
            @Valid @RequestBody UpdateLocationRequest request) {
        Driver driver = driverService.getDriverByEmail(userDetails.getUsername());
        driverLocationService.updateDriverLocation(driver.getId(), request.getLatitude(), request.getLongitude());
        return ResponseEntity.ok(ApiResponse.success(null, "Location updated"));
    }

    @GetMapping("/api/driver/profile")
    @PreAuthorize("hasRole('DRIVER')")
    @ResponseBody
    public ResponseEntity<ApiResponse<Driver>> getProfile(@AuthenticationPrincipal UserDetails userDetails) {
        Driver driver = driverService.getDriverByEmail(userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success(driver, "Profile fetched"));
    }

    @GetMapping("/api/driver/trips")
    @PreAuthorize("hasRole('DRIVER')")
    @ResponseBody
    public ResponseEntity<ApiResponse<List<RideResponse>>> getTrips(@AuthenticationPrincipal UserDetails userDetails) {
        Driver driver = driverService.getDriverByEmail(userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success(rideService.getDriverRideHistory(driver.getId()), "Trips fetched"));
    }

    @GetMapping("/api/driver/earnings")
    @PreAuthorize("hasRole('DRIVER')")
    @ResponseBody
    public ResponseEntity<ApiResponse<BigDecimal>> getEarnings(@AuthenticationPrincipal UserDetails userDetails) {
        Driver driver = driverService.getDriverByEmail(userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success(driverService.getTotalEarnings(driver.getId()), "Earnings fetched"));
    }
}
