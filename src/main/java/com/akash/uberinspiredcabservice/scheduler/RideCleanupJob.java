package com.akash.uberinspiredcabservice.scheduler;

import com.akash.uberinspiredcabservice.entity.Ride;
import com.akash.uberinspiredcabservice.enums.RideStatus;
import com.akash.uberinspiredcabservice.repository.RideRepository;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.quartz.Job;
import org.quartz.JobExecutionContext;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Quartz Scheduler Job: Cleans up stalled REQUESTED rides.
 * Runs every 2 minutes. Any ride in REQUESTED status older than 5 minutes
 * is automatically cancelled (driver did not accept in time).
 */
@Component
public class RideCleanupJob implements Job {

    private static final Logger logger = LogManager.getLogger(RideCleanupJob.class);
    private static final int TIMEOUT_MINUTES = 5;

    @Autowired
    private RideRepository rideRepository;

    @Override
    @Transactional
    public void execute(JobExecutionContext context) {
        logger.info("RideCleanupJob started at {}", LocalDateTime.now());

        LocalDateTime cutoff = LocalDateTime.now().minusMinutes(TIMEOUT_MINUTES);
        List<Ride> stalledRides = rideRepository.findStalledRequestedRides(cutoff);

        if (stalledRides.isEmpty()) {
            logger.debug("No stalled rides found.");
            return;
        }

        logger.warn("Found {} stalled REQUESTED rides. Cancelling...", stalledRides.size());

        stalledRides.forEach(ride -> {
            ride.setStatus(RideStatus.CANCELLED);
            ride.setCancellationReason("No driver accepted the ride within " + TIMEOUT_MINUTES + " minutes");
            ride.setCancelledBy("SYSTEM");
            rideRepository.save(ride);
            logger.info("Auto-cancelled ride ID: {}", ride.getId());
        });

        logger.info("RideCleanupJob completed. Cancelled {} rides.", stalledRides.size());
    }
}
