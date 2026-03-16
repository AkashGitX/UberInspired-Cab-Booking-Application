package com.akash.uberinspiredcabservice.repository;

import com.akash.uberinspiredcabservice.entity.Ride;
import com.akash.uberinspiredcabservice.enums.RideStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface RideRepository extends JpaRepository<Ride, Long> {

    List<Ride> findByUserIdOrderByCreatedAtDesc(Long userId);

    List<Ride> findByDriverIdOrderByCreatedAtDesc(Long driverId);

    List<Ride> findByStatus(RideStatus status);

    List<Ride> findByUserIdAndStatus(Long userId, RideStatus status);

    List<Ride> findByDriverIdAndStatus(Long driverId, RideStatus status);

    Optional<Ride> findByUserIdAndStatusIn(Long userId, List<RideStatus> statuses);

    Optional<Ride> findByDriverIdAndStatusIn(Long driverId, List<RideStatus> statuses);

    @Query("SELECT r FROM Ride r WHERE r.status = 'REQUESTED' AND r.createdAt < :cutoff")
    List<Ride> findStalledRequestedRides(@Param("cutoff") LocalDateTime cutoff);

    @Query("SELECT COUNT(r) FROM Ride r WHERE r.driver.id = :driverId AND r.status = 'COMPLETED'")
    Long countCompletedRidesByDriver(@Param("driverId") Long driverId);

    @Query("SELECT SUM(r.finalFare) FROM Ride r WHERE r.driver.id = :driverId AND r.status = 'PAID'")
    java.math.BigDecimal sumEarningsByDriver(@Param("driverId") Long driverId);
}
