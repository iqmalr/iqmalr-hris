package com.iqmalr.iqmalrhris.config;

import com.iqmalr.iqmalrhris.service.MaintenanceService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class MaintenanceJob {
    private final MaintenanceService maintenanceService;

    @Scheduled(initialDelayString = "${app.maintenance.interval-ms}", fixedDelayString = "${app.maintenance.interval-ms}")
    public void run() {
        int closed = maintenanceService.closeStaleSessions();
        int purged = maintenanceService.purgeOldTrackPoints();
        int anomalies = maintenanceService.detectAccuracyAnomalies();
        if (closed > 0 || purged > 0 || anomalies > 0) {
            log.info("maintenance closedSessions={} purgedTrackPoints={} accuracyAnomalies={}", closed, purged, anomalies);
        }
    }
}
