package com.akash.uberinspiredcabservice.scheduler;

import com.akash.uberinspiredcabservice.entity.Driver;
import com.akash.uberinspiredcabservice.enums.DriverStatus;
import com.akash.uberinspiredcabservice.repository.DriverRepository;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.quartz.Job;
import org.quartz.JobExecutionContext;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Quartz Scheduler Job: Syncs online driver locations from DB to Redis.
 * Runs every 30 seconds to keep Redis cache fresh.
 * Fails gracefully if Redis is unavailable.
 */
@Component
public class DriverLocationSyncJob implements Job {

    private static final Logger logger = LogManager.getLogger(DriverLocationSyncJob.class);
    private static final String REDIS_KEY_PREFIX = "driver:location:";
    private static final long TTL_SECONDS = 300L;

    @Autowired
    private DriverRepository driverRepository;

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    @Override
    public void execute(JobExecutionContext context) {
        logger.debug("DriverLocationSyncJob started");

        try {
            List<Driver> onlineDrivers = driverRepository.findByStatus(DriverStatus.ONLINE);

            onlineDrivers.stream()
                    .filter(d -> d.getCurrentLatitude() != null && d.getCurrentLongitude() != null)
                    .forEach(driver -> {
                        try {
                            String key = REDIS_KEY_PREFIX + driver.getId();
                            String value = String.format(
                                    "{\"lat\":%s,\"lng\":%s,\"name\":\"%s\",\"vehicle\":\"%s\"}",
                                    driver.getCurrentLatitude(), driver.getCurrentLongitude(),
                                    driver.getFullName(), driver.getVehicleNumber());
                            redisTemplate.opsForValue().set(key, value, TTL_SECONDS, TimeUnit.SECONDS);
                        } catch (Exception ex) {
                            logger.debug("Redis write failed for driver {}: {}", driver.getId(), ex.getMessage());
                        }
                    });

            logger.debug("DriverLocationSyncJob: synced {} driver locations", onlineDrivers.size());
        } catch (Exception ex) {
            logger.error("DriverLocationSyncJob failed: {}", ex.getMessage());
        }
    }
}
