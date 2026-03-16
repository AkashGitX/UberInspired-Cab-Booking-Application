package com.akash.uberinspiredcabservice.repository;

import com.akash.uberinspiredcabservice.entity.Driver;
import com.akash.uberinspiredcabservice.enums.DriverStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface DriverRepository extends JpaRepository<Driver, Long> {

    Optional<Driver> findByEmail(String email);

    boolean existsByEmail(String email);

    boolean existsByPhone(String phone);

    boolean existsByLicenseNumber(String licenseNumber);

    List<Driver> findByStatus(DriverStatus status);

    /**
     * ⭐ PRODUCTION SAFE PostGIS Query
     * Uses CAST instead of ::geography to avoid Hibernate syntax conflict
     */
    @Query(value = """
            SELECT d.* FROM drivers d
            WHERE d.status = 'ONLINE'
              AND d.account_non_locked = true
              AND d.enabled = true
              AND d.current_latitude IS NOT NULL
              AND d.current_longitude IS NOT NULL
              AND ST_DWithin(
                  CAST(ST_MakePoint(d.current_longitude, d.current_latitude) AS geography),
                  CAST(ST_MakePoint(:longitude, :latitude) AS geography),
                  :radiusMeters
              )
            ORDER BY ST_Distance(
                  CAST(ST_MakePoint(d.current_longitude, d.current_latitude) AS geography),
                  CAST(ST_MakePoint(:longitude, :latitude) AS geography)
            )
            LIMIT :limit
            """, nativeQuery = true)
    List<Driver> findNearestAvailableDrivers(
            @Param("latitude") Double latitude,
            @Param("longitude") Double longitude,
            @Param("radiusMeters") Double radiusMeters,
            @Param("limit") int limit
    );

    /**
     * ⭐ FALLBACK QUERY (No PostGIS needed)
     * Great circle distance using Haversine formula
     */
    @Query(value = """
            SELECT d.* FROM drivers d
            WHERE d.status = 'ONLINE'
              AND d.account_non_locked = true
              AND d.enabled = true
              AND d.current_latitude IS NOT NULL
              AND d.current_longitude IS NOT NULL
              AND (
                  6371 * acos(
                      cos(radians(:latitude)) * cos(radians(d.current_latitude))
                      * cos(radians(d.current_longitude) - radians(:longitude))
                      + sin(radians(:latitude)) * sin(radians(d.current_latitude))
                  )
              ) <= :radiusKm
            ORDER BY (
                  6371 * acos(
                      cos(radians(:latitude)) * cos(radians(d.current_latitude))
                      * cos(radians(d.current_longitude) - radians(:longitude))
                      + sin(radians(:latitude)) * sin(radians(d.current_latitude))
                  )
            )
            LIMIT :limit
            """, nativeQuery = true)
    List<Driver> findNearestDriversHaversine(
            @Param("latitude") Double latitude,
            @Param("longitude") Double longitude,
            @Param("radiusKm") Double radiusKm,
            @Param("limit") int limit
    );
}