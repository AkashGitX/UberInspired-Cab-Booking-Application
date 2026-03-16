package com.akash.uberinspiredcabservice.controller;

import com.akash.uberinspiredcabservice.dto.request.PaymentRequest;
import com.akash.uberinspiredcabservice.dto.response.ApiResponse;
import com.akash.uberinspiredcabservice.dto.response.PaymentResponse;
import com.akash.uberinspiredcabservice.service.PaymentService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping("/initiate")
    @PreAuthorize("hasRole('USER')")
    public ResponseEntity<ApiResponse<PaymentResponse>> initiatePayment(
            @AuthenticationPrincipal UserDetails userDetails,
            @Valid @RequestBody PaymentRequest request) {
        PaymentResponse response = paymentService.initiatePayment(userDetails.getUsername(), request);
        return ResponseEntity.ok(ApiResponse.success(response, "Payment initiated"));
    }

    @PostMapping("/confirm/{paymentIntentId}")
    @PreAuthorize("hasRole('USER')")
    public ResponseEntity<ApiResponse<PaymentResponse>> confirmPayment(
            @PathVariable String paymentIntentId) {
        PaymentResponse response = paymentService.confirmPayment(paymentIntentId);
        return ResponseEntity.ok(ApiResponse.success(response, "Payment confirmed successfully"));
    }

    @PostMapping("/complete/{rideId}")
    @PreAuthorize("hasRole('USER')")
    public ResponseEntity<ApiResponse<PaymentResponse>> markComplete(@PathVariable Long rideId) {
        PaymentResponse response = paymentService.markPaymentComplete(rideId);
        return ResponseEntity.ok(ApiResponse.success(response, "Ride marked as paid"));
    }
}
