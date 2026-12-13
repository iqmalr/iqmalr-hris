package com.iqmalr.iqmalrhris.service;

public interface MaintenanceService {
    int closeStaleSessions();

    int purgeOldTrackPoints();

    int detectAccuracyAnomalies();
}
