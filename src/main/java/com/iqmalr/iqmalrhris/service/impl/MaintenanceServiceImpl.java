package com.iqmalr.iqmalrhris.service.impl;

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

    private final JdbcTemplate jdbc;
    private final Clock clock;
    @Value("${app.attendance.auto-close-hours}")
    private int autoCloseHours;
    @Value("${app.tracking.retention-days}")
    private int retentionDays;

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
}
