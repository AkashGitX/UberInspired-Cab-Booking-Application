package com.akash.uberinspiredcabservice.controller;

import com.akash.uberinspiredcabservice.dto.response.ApiResponse;
import com.akash.uberinspiredcabservice.dto.response.PaymentResponse;
import com.akash.uberinspiredcabservice.dto.response.RideResponse;
import com.akash.uberinspiredcabservice.entity.User;
import com.akash.uberinspiredcabservice.repository.UserRepository;
import com.akash.uberinspiredcabservice.service.PaymentService;
import com.akash.uberinspiredcabservice.service.RideService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Controller
public class UserController {

    private final UserRepository userRepository;
    private final RideService rideService;
    private final PaymentService paymentService;

    public UserController(UserRepository userRepository,
                          RideService rideService,
                          PaymentService paymentService) {
        this.userRepository = userRepository;
        this.rideService = rideService;
        this.paymentService = paymentService;
    }

    // ===== THYMELEAF PAGES =====

    @GetMapping("/user/dashboard")
    @PreAuthorize("hasRole('USER')")
    public String userDashboard(@AuthenticationPrincipal UserDetails userDetails, Model model) {
        User user = userRepository.findByEmail(userDetails.getUsername()).orElseThrow();
        model.addAttribute("user", user);
        return "user-dashboard";
    }

    @GetMapping("/user/book-ride")
    @PreAuthorize("hasRole('USER')")
    public String bookRidePage(Model model) {
        return "book-ride";
    }

    @GetMapping("/user/trip-history")
    @PreAuthorize("hasRole('USER')")
    public String tripHistory(@AuthenticationPrincipal UserDetails userDetails, Model model) {
        User user = userRepository.findByEmail(userDetails.getUsername()).orElseThrow();
        List<RideResponse> trips = rideService.getUserRideHistory(user.getId());
        model.addAttribute("trips", trips);
        return "trip-history";
    }

    @GetMapping("/user/payment-history")
    @PreAuthorize("hasRole('USER')")
    public String paymentHistory(@AuthenticationPrincipal UserDetails userDetails, Model model) {
        User user = userRepository.findByEmail(userDetails.getUsername()).orElseThrow();
        List<PaymentResponse> payments = paymentService.getUserPaymentHistory(user.getId());
        model.addAttribute("payments", payments);
        return "payment-history";
    }

    @GetMapping("/user/ride-tracking/{rideId}")
    @PreAuthorize("hasRole('USER')")
    public String rideTracking(@PathVariable Long rideId, Model model) {
        model.addAttribute("rideId", rideId);
        model.addAttribute("ride", rideService.getRideById(rideId));
        return "ride-tracking";
    }

    @GetMapping("/user/payment/{rideId}")
    @PreAuthorize("hasRole('USER')")
    public String paymentPage(@PathVariable Long rideId, Model model) {
        model.addAttribute("rideId", rideId);
        model.addAttribute("ride", rideService.getRideById(rideId));
        return "payment";
    }

    // ===== REST API =====

    @GetMapping("/api/user/profile")
    @PreAuthorize("hasRole('USER')")
    @ResponseBody
    public ResponseEntity<ApiResponse<User>> getProfile(@AuthenticationPrincipal UserDetails userDetails) {
        User user = userRepository.findByEmail(userDetails.getUsername()).orElseThrow();
        return ResponseEntity.ok(ApiResponse.success(user, "Profile fetched"));
    }

    @GetMapping("/api/user/trips")
    @PreAuthorize("hasRole('USER')")
    @ResponseBody
    public ResponseEntity<ApiResponse<List<RideResponse>>> getTrips(@AuthenticationPrincipal UserDetails userDetails) {
        User user = userRepository.findByEmail(userDetails.getUsername()).orElseThrow();
        return ResponseEntity.ok(ApiResponse.success(rideService.getUserRideHistory(user.getId()), "Trips fetched"));
    }

    @GetMapping("/api/user/payments")
    @PreAuthorize("hasRole('USER')")
    @ResponseBody
    public ResponseEntity<ApiResponse<List<PaymentResponse>>> getPayments(@AuthenticationPrincipal UserDetails userDetails) {
        User user = userRepository.findByEmail(userDetails.getUsername()).orElseThrow();
        return ResponseEntity.ok(ApiResponse.success(paymentService.getUserPaymentHistory(user.getId()), "Payments fetched"));
    }
}
