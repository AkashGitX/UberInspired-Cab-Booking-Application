package com.akash.uberinspiredcabservice.config;

import com.akash.uberinspiredcabservice.scheduler.RideCleanupJob;
import com.akash.uberinspiredcabservice.scheduler.DriverLocationSyncJob;
import com.akash.uberinspiredcabservice.scheduler.EarningsSettlementJob;
import org.quartz.*;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class QuartzConfig {

    // ===== RIDE CLEANUP JOB — runs every 2 minutes =====
    @Bean
    public JobDetail rideCleanupJobDetail() {
        return JobBuilder.newJob(RideCleanupJob.class)
                .withIdentity("rideCleanupJob")
                .withDescription("Cleans up stalled REQUESTED rides that have not been accepted")
                .storeDurably()
                .build();
    }

    @Bean
    public Trigger rideCleanupTrigger(JobDetail rideCleanupJobDetail) {
        return TriggerBuilder.newTrigger()
                .forJob(rideCleanupJobDetail)
                .withIdentity("rideCleanupTrigger")
                .withSchedule(CronScheduleBuilder.cronSchedule("0 */2 * * * ?"))
                .build();
    }

    // ===== DRIVER LOCATION SYNC JOB — runs every 30 seconds =====
    @Bean
    public JobDetail driverLocationSyncJobDetail() {
        return JobBuilder.newJob(DriverLocationSyncJob.class)
                .withIdentity("driverLocationSyncJob")
                .withDescription("Syncs driver locations from DB to Redis cache")
                .storeDurably()
                .build();
    }

    @Bean
    public Trigger driverLocationSyncTrigger(JobDetail driverLocationSyncJobDetail) {
        return TriggerBuilder.newTrigger()
                .forJob(driverLocationSyncJobDetail)
                .withIdentity("driverLocationSyncTrigger")
                .withSchedule(SimpleScheduleBuilder.simpleSchedule()
                        .withIntervalInSeconds(30)
                        .repeatForever())
                .build();
    }

    // ===== EARNINGS SETTLEMENT JOB — runs daily at midnight =====
    @Bean
    public JobDetail earningsSettlementJobDetail() {
        return JobBuilder.newJob(EarningsSettlementJob.class)
                .withIdentity("earningsSettlementJob")
                .withDescription("Processes daily driver earnings settlements")
                .storeDurably()
                .build();
    }

    @Bean
    public Trigger earningsSettlementTrigger(JobDetail earningsSettlementJobDetail) {
        return TriggerBuilder.newTrigger()
                .forJob(earningsSettlementJobDetail)
                .withIdentity("earningsSettlementTrigger")
                .withSchedule(CronScheduleBuilder.dailyAtHourAndMinute(0, 0))
                .build();
    }
}
