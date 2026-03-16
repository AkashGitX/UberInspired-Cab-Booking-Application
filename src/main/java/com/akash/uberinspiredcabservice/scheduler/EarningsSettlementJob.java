package com.akash.uberinspiredcabservice.scheduler;

import com.akash.uberinspiredcabservice.entity.Driver;
import com.akash.uberinspiredcabservice.repository.DriverRepository;
import com.akash.uberinspiredcabservice.repository.RideRepository;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.quartz.Job;
import org.quartz.JobExecutionContext;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

/**
 * Quartz Scheduler Job: Daily earnings settlement for all drivers.
 * Runs at midnight every day. Updates each driver's totalEarnings from paid rides.
 */
@Component
public class EarningsSettlementJob implements Job {

    private static final Logger logger = LogManager.getLogger(EarningsSettlementJob.class);

    @Autowired
    private DriverRepository driverRepository;

    @Autowired
    private RideRepository rideRepository;

    @Override
    @Transactional
    public void execute(JobExecutionContext context) {
        logger.info("EarningsSettlementJob started — processing daily settlements");

        try {
            List<Driver> allDrivers = driverRepository.findAll();

            for (Driver driver : allDrivers) {
                BigDecimal totalEarnings = rideRepository.sumEarningsByDriver(driver.getId());
                if (totalEarnings != null) {
                    driver.setTotalEarnings(totalEarnings);
                    driverRepository.save(driver);
                }
            }

            logger.info("EarningsSettlementJob completed for {} drivers", allDrivers.size());
        } catch (Exception ex) {
            logger.error("EarningsSettlementJob failed: {}", ex.getMessage(), ex);
        }
    }
}
