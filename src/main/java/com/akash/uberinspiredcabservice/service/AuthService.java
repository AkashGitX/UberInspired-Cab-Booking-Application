package com.akash.uberinspiredcabservice.service;

import com.akash.uberinspiredcabservice.dto.request.LoginRequest;
import com.akash.uberinspiredcabservice.dto.request.RegisterRequest;
import com.akash.uberinspiredcabservice.dto.response.AuthResponse;
import com.akash.uberinspiredcabservice.entity.Driver;
import com.akash.uberinspiredcabservice.entity.User;
import com.akash.uberinspiredcabservice.enums.DriverStatus;
import com.akash.uberinspiredcabservice.enums.UserRole;
import com.akash.uberinspiredcabservice.exception.DuplicateResourceException;
import com.akash.uberinspiredcabservice.repository.DriverRepository;
import com.akash.uberinspiredcabservice.repository.UserRepository;
import com.akash.uberinspiredcabservice.security.JwtTokenProvider;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private static final Logger logger = LogManager.getLogger(AuthService.class);

    private final UserRepository userRepository;
    private final DriverRepository driverRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtTokenProvider jwtTokenProvider;

    public AuthService(UserRepository userRepository,
                       DriverRepository driverRepository,
                       PasswordEncoder passwordEncoder,
                       AuthenticationManager authenticationManager,
                       JwtTokenProvider jwtTokenProvider) {
        this.userRepository = userRepository;
        this.driverRepository = driverRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtTokenProvider = jwtTokenProvider;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        // Check email uniqueness across both tables
        if (userRepository.existsByEmail(request.getEmail()) ||
            driverRepository.existsByEmail(request.getEmail())) {
            throw new DuplicateResourceException("Email is already registered: " + request.getEmail());
        }

        if (request.getRole() == UserRole.DRIVER) {
            return registerDriver(request);
        } else {
            return registerUser(request);
        }
    }

    private AuthResponse registerUser(RegisterRequest request) {
        User user = User.builder()
                .fullName(request.getFullName())
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .phone(request.getPhone())
                .role(UserRole.USER)
                .enabled(true)
                .accountNonLocked(true)
                .build();

        userRepository.save(user);
        logger.info("New USER registered: {}", request.getEmail());

        String token = jwtTokenProvider.generateTokenFromUsername(user.getEmail());
        return AuthResponse.builder()
                .token(token)
                .tokenType("Bearer")
                .userId(user.getId())
                .email(user.getEmail())
                .fullName(user.getFullName())
                .role(UserRole.USER)
                .message("User registered successfully")
                .build();
    }

    private AuthResponse registerDriver(RegisterRequest request) {
        Driver driver = Driver.builder()
                .fullName(request.getFullName())
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .phone(request.getPhone())
                .role(UserRole.DRIVER)
                .status(DriverStatus.PENDING_VERIFICATION)
                .licenseNumber(request.getLicenseNumber())
                .vehicleNumber(request.getVehicleNumber())
                .vehicleModel(request.getVehicleModel())
                .vehicleColor(request.getVehicleColor())
                .vehicleType(request.getVehicleType())
                .enabled(true)
                .accountNonLocked(true)
                .build();

        driverRepository.save(driver);
        logger.info("New DRIVER registered: {} (pending verification)", request.getEmail());

        String token = jwtTokenProvider.generateTokenFromUsername(driver.getEmail());
        return AuthResponse.builder()
                .token(token)
                .tokenType("Bearer")
                .userId(driver.getId())
                .email(driver.getEmail())
                .fullName(driver.getFullName())
                .role(UserRole.DRIVER)
                .message("Driver registered successfully. Awaiting admin verification.")
                .build();
    }

    public AuthResponse login(LoginRequest request) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getEmail(), request.getPassword())
        );
        SecurityContextHolder.getContext().setAuthentication(authentication);
        String token = jwtTokenProvider.generateToken(authentication);

        // Find user details from either table
        var userOpt = userRepository.findByEmail(request.getEmail());
        if (userOpt.isPresent()) {
            User user = userOpt.get();
            logger.info("USER logged in: {}", request.getEmail());
            return AuthResponse.builder()
                    .token(token)
                    .tokenType("Bearer")
                    .userId(user.getId())
                    .email(user.getEmail())
                    .fullName(user.getFullName())
                    .role(user.getRole())
                    .message("Login successful")
                    .build();
        }

        var driverOpt = driverRepository.findByEmail(request.getEmail());
        if (driverOpt.isPresent()) {
            Driver driver = driverOpt.get();
            logger.info("DRIVER logged in: {}", request.getEmail());
            return AuthResponse.builder()
                    .token(token)
                    .tokenType("Bearer")
                    .userId(driver.getId())
                    .email(driver.getEmail())
                    .fullName(driver.getFullName())
                    .role(driver.getRole())
                    .message("Login successful")
                    .build();
        }

        throw new RuntimeException("User not found after authentication");
    }
}
