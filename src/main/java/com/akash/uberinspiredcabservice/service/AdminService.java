package com.akash.uberinspiredcabservice.service;

import com.akash.uberinspiredcabservice.entity.Driver;
import com.akash.uberinspiredcabservice.entity.Ride;
import com.akash.uberinspiredcabservice.entity.User;
import com.akash.uberinspiredcabservice.enums.DriverStatus;
import com.akash.uberinspiredcabservice.exception.BusinessException;
import com.akash.uberinspiredcabservice.exception.ResourceNotFoundException;
import com.akash.uberinspiredcabservice.repository.DriverRepository;
import com.akash.uberinspiredcabservice.repository.RideRepository;
import com.akash.uberinspiredcabservice.repository.UserRepository;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AdminService {

    private static final Logger logger = LogManager.getLogger(AdminService.class);

    private final DriverRepository driverRepository;
    private final UserRepository userRepository;
    private final RideRepository rideRepository;

    public AdminService(DriverRepository driverRepository,
                        UserRepository userRepository,
                        RideRepository rideRepository) {
        this.driverRepository = driverRepository;
        this.userRepository = userRepository;
        this.rideRepository = rideRepository;
    }

    @Transactional
    public Driver verifyDriver(Long driverId) {
        Driver driver = driverRepository.findById(driverId)
                .orElseThrow(() -> new ResourceNotFoundException("Driver", driverId));
        if (driver.getStatus() != DriverStatus.PENDING_VERIFICATION) {
            throw new BusinessException("Driver is not in PENDING_VERIFICATION status.");
        }
        driver.setStatus(DriverStatus.OFFLINE);
        driverRepository.save(driver);
        logger.info("Admin verified driver ID: {}", driverId);
        return driver;
    }

    @Transactional
    public Driver blockDriver(Long driverId, String reason) {
        Driver driver = driverRepository.findById(driverId)
                .orElseThrow(() -> new ResourceNotFoundException("Driver", driverId));
        driver.setStatus(DriverStatus.BLOCKED);
        driver.setAccountNonLocked(false);
        driverRepository.save(driver);
        logger.warn("Admin blocked driver ID: {} — Reason: {}", driverId, reason);
        return driver;
    }

    @Transactional
    public Driver unblockDriver(Long driverId) {
        Driver driver = driverRepository.findById(driverId)
                .orElseThrow(() -> new ResourceNotFoundException("Driver", driverId));
        driver.setStatus(DriverStatus.OFFLINE);
        driver.setAccountNonLocked(true);
        driverRepository.save(driver);
        logger.info("Admin unblocked driver ID: {}", driverId);
        return driver;
    }

    @Transactional
    public User blockUser(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", userId));
        user.setEnabled(false);
        user.setAccountNonLocked(false);
        userRepository.save(user);
        logger.warn("Admin blocked user ID: {}", userId);
        return user;
    }

    public List<Driver> getAllDrivers() {
        return driverRepository.findAll();
    }

    public List<Driver> getPendingDrivers() {
        return driverRepository.findByStatus(DriverStatus.PENDING_VERIFICATION);
    }

    public List<User> getAllUsers() {
        return userRepository.findAll();
    }

    public List<Ride> getAllRides() {
        return rideRepository.findAll();
    }
}
