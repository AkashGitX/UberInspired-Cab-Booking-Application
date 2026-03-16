package com.akash.uberinspiredcabservice.dto.request;

import com.akash.uberinspiredcabservice.enums.UserRole;
import jakarta.validation.constraints.*;
import lombok.Data;

@Data
public class RegisterRequest {

    @NotBlank(message = "Full name is required")
    private String fullName;

    @NotBlank(message = "Email is required")
    @Email(message = "Please provide a valid email")
    private String email;

    @NotBlank(message = "Password is required")
    @Size(min = 8, message = "Password must be at least 8 characters")
    private String password;

    @Pattern(regexp = "^[0-9]{10,15}$", message = "Please provide a valid phone number")
    private String phone;

    @NotNull(message = "Role is required")
    private UserRole role;

    // Driver-specific fields
    private String licenseNumber;
    private String vehicleNumber;
    private String vehicleModel;
    private String vehicleColor;
    private String vehicleType;
}
