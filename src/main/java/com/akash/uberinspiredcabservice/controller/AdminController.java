package com.akash.uberinspiredcabservice.controller;

import com.akash.uberinspiredcabservice.dto.response.ApiResponse;
import com.akash.uberinspiredcabservice.entity.Driver;
import com.akash.uberinspiredcabservice.entity.Ride;
import com.akash.uberinspiredcabservice.entity.User;
import com.akash.uberinspiredcabservice.service.AdminService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final AdminService adminService;

    public AdminController(AdminService adminService) {
        this.adminService = adminService;
    }

    @PostMapping("/drivers/{driverId}/verify")
    public ResponseEntity<ApiResponse<Driver>> verifyDriver(@PathVariable Long driverId) {
        Driver driver = adminService.verifyDriver(driverId);
        return ResponseEntity.ok(ApiResponse.success(driver, "Driver verified successfully"));
    }

    @PostMapping("/drivers/{driverId}/block")
    public ResponseEntity<ApiResponse<Driver>> blockDriver(
            @PathVariable Long driverId,
            @RequestBody(required = false) Map<String, String> body) {
        String reason = body != null ? body.getOrDefault("reason", "Blocked by admin") : "Blocked by admin";
        Driver driver = adminService.blockDriver(driverId, reason);
        return ResponseEntity.ok(ApiResponse.success(driver, "Driver blocked"));
    }

    @PostMapping("/drivers/{driverId}/unblock")
    public ResponseEntity<ApiResponse<Driver>> unblockDriver(@PathVariable Long driverId) {
        Driver driver = adminService.unblockDriver(driverId);
        return ResponseEntity.ok(ApiResponse.success(driver, "Driver unblocked"));
    }

    @PostMapping("/users/{userId}/block")
    public ResponseEntity<ApiResponse<User>> blockUser(@PathVariable Long userId) {
        User user = adminService.blockUser(userId);
        return ResponseEntity.ok(ApiResponse.success(user, "User blocked"));
    }

    @GetMapping("/drivers")
    public ResponseEntity<ApiResponse<List<Driver>>> getAllDrivers() {
        return ResponseEntity.ok(ApiResponse.success(adminService.getAllDrivers(), "All drivers fetched"));
    }

    @GetMapping("/drivers/pending")
    public ResponseEntity<ApiResponse<List<Driver>>> getPendingDrivers() {
        return ResponseEntity.ok(ApiResponse.success(adminService.getPendingDrivers(), "Pending verification drivers"));
    }

    @GetMapping("/users")
    public ResponseEntity<ApiResponse<List<User>>> getAllUsers() {
        return ResponseEntity.ok(ApiResponse.success(adminService.getAllUsers(), "All users fetched"));
    }

    @GetMapping("/rides")
    public ResponseEntity<ApiResponse<List<Ride>>> getAllRides() {
        return ResponseEntity.ok(ApiResponse.success(adminService.getAllRides(), "All rides fetched"));
    }
}
