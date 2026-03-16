package com.akash.uberinspiredcabservice.service;

import com.akash.uberinspiredcabservice.entity.Driver;
import com.akash.uberinspiredcabservice.enums.DriverStatus;
import com.akash.uberinspiredcabservice.exception.BusinessException;
import com.akash.uberinspiredcabservice.exception.ResourceNotFoundException;
import com.akash.uberinspiredcabservice.repository.DriverRepository;
import com.akash.uberinspiredcabservice.repository.RideRepository;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
public class DriverService {

    private static final Logger logger = LogManager.getLogger(DriverService.class);

    private final DriverRepository driverRepository;
    private final RideRepository rideRepository;

    public DriverService(DriverRepository driverRepository, RideRepository rideRepository) {
        this.driverRepository = driverRepository;
        this.rideRepository = rideRepository;
    }

    @Transactional
    public Driver toggleAvailability(Long driverId) {
        Driver driver = driverRepository.findById(driverId)
                .orElseThrow(() -> new ResourceNotFoundException("Driver", driverId));

        if (driver.getStatus() == DriverStatus.PENDING_VERIFICATION) {
            throw new BusinessException("Your account is pending admin verification.");
        }
        if (driver.getStatus() == DriverStatus.BLOCKED) {
            throw new BusinessException("Your account has been blocked. Contact admin.");
        }
        if (driver.getStatus() == DriverStatus.ON_TRIP) {
            throw new BusinessException("Cannot change availability while on a trip.");
        }

        DriverStatus newStatus = driver.getStatus() == DriverStatus.ONLINE
                ? DriverStatus.OFFLINE : DriverStatus.ONLINE;
        driver.setStatus(newStatus);
        driverRepository.save(driver);

        logger.info("Driver {} toggled to {}", driverId, newStatus);
        return driver;
    }

    public Driver getDriverById(Long driverId) {
        return driverRepository.findById(driverId)
                .orElseThrow(() -> new ResourceNotFoundException("Driver", driverId));
    }

    public Driver getDriverByEmail(String email) {
        return driverRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("Driver not found: " + email));
    }

    @Transactional
    public Driver updateProfile(Long driverId, String fullName, String phone, String vehicleModel, String vehicleColor) {
        Driver driver = driverRepository.findById(driverId)
                .orElseThrow(() -> new ResourceNotFoundException("Driver", driverId));
        if (fullName != null) driver.setFullName(fullName);
        if (phone != null) driver.setPhone(phone);
        if (vehicleModel != null) driver.setVehicleModel(vehicleModel);
        if (vehicleColor != null) driver.setVehicleColor(vehicleColor);
        return driverRepository.save(driver);
    }

    public BigDecimal getTotalEarnings(Long driverId) {
        BigDecimal earnings = rideRepository.sumEarningsByDriver(driverId);
        return earnings != null ? earnings : BigDecimal.ZERO;
    }

    public Long getTotalTrips(Long driverId) {
        return rideRepository.countCompletedRidesByDriver(driverId);
    }
}
