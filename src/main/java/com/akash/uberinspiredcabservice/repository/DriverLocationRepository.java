package com.akash.uberinspiredcabservice.repository;

/**
 * Redis-based driver location is now handled via RedisTemplate directly
 * in DriverLocationService for better graceful degradation.
 *
 * This interface is kept as a placeholder to avoid package scan issues.
 */
public interface DriverLocationRepository {
}
