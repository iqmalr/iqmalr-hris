package com.iqmalr.iqmalrhris.service.impl;

import com.iqmalr.iqmalrhris.constant.Constant;
import com.iqmalr.iqmalrhris.service.MaintenanceService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class MaintenanceServiceImpl implements MaintenanceService {
    private static final String CLOSE_STALE = "UPDATE t_attendance SET check_out_at = check_in_at + make_interval(hours => ?), auto_closed = true, updated_at = ? "
            + "WHERE check_out_at IS NULL AND check_in_at < ?";
    private static final String PURGE_POINTS = "DELETE FROM t_track_point WHERE recorded_at < ?";
    private static final String DETECT_ACCURACY = "INSERT INTO t_anomaly (id, tenant_id, employee_id, track_point_id, type, recorded_at, created_at) "
            + "SELECT gen_random_uuid(), tenant_id, employee_id, id, 'SUSPICIOUS_ACCURACY', recorded_at, ? FROM ("
            + "SELECT id, tenant_id, employee_id, recorded_at, accuracy_meters, "
            + "ROW_NUMBER() OVER (PARTITION BY attendance_id, accuracy_meters, grp ORDER BY recorded_at, id) AS pos, "
            + "COUNT(*) OVER (PARTITION BY attendance_id, accuracy_meters, grp) AS len FROM ("
            + "SELECT id, tenant_id, employee_id, attendance_id, recorded_at, accuracy_meters, "
            + "ROW_NUMBER() OVER (PARTITION BY attendance_id ORDER BY recorded_at, id) "
            + "- ROW_NUMBER() OVER (PARTITION BY attendance_id, accuracy_meters ORDER BY recorded_at, id) AS grp "
            + "FROM t_track_point WHERE attendance_id IN (SELECT attendance_id FROM t_track_point WHERE created_at >= ?)) g) r "
            + "WHERE pos = 1 AND (accuracy_meters = 0 OR len >= ?) ON CONFLICT (track_point_id, type) DO NOTHING";

    private final JdbcTemplate jdbc;
    private final Clock clock;
    @Value("${app.attendance.auto-close-hours}")
    private int autoCloseHours;
    @Value("${app.tracking.retention-days}")
    private int retentionDays;
    @Value("${app.anomaly.constant-accuracy-run}")
    private int constantAccuracyRun;

    @Override
    @Transactional
    public int closeStaleSessions() {
        LocalDateTime now = LocalDateTime.now(clock);
        return jdbc.update(CLOSE_STALE, autoCloseHours, now, now.minusHours(autoCloseHours));
    }

    @Override
    @Transactional
    public int purgeOldTrackPoints() {
        return jdbc.update(PURGE_POINTS, LocalDateTime.now(clock).minusDays(retentionDays));
    }

    @Override
    @Transactional
    public int detectAccuracyAnomalies() {
        LocalDateTime now = LocalDateTime.now(clock);
        return jdbc.update(DETECT_ACCURACY, now, now.minusHours(Constant.ANOMALY_SCAN_HOURS), constantAccuracyRun);
    }
}
