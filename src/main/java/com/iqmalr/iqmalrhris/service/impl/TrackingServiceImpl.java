package com.iqmalr.iqmalrhris.service.impl;

import com.iqmalr.iqmalrhris.constant.Constant;
import com.iqmalr.iqmalrhris.entity.Attendance;
import com.iqmalr.iqmalrhris.entity.Employee;
import com.iqmalr.iqmalrhris.entity.UserAccount;
import com.iqmalr.iqmalrhris.model.request.TrackBatchRequest;
import com.iqmalr.iqmalrhris.model.request.TrackPointRequest;
import com.iqmalr.iqmalrhris.model.response.TrackBatchResponse;
import com.iqmalr.iqmalrhris.model.response.TrackPointResponse;
import com.iqmalr.iqmalrhris.repository.AttendanceRepository;
import com.iqmalr.iqmalrhris.repository.EmployeeRepository;
import com.iqmalr.iqmalrhris.repository.TrackPointRepository;
import com.iqmalr.iqmalrhris.service.CurrentUser;
import com.iqmalr.iqmalrhris.service.EmployeeScope;
import com.iqmalr.iqmalrhris.service.TrackingService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TrackingServiceImpl implements TrackingService {
    private static final String INSERT = "INSERT INTO t_track_point (id, tenant_id, employee_id, attendance_id, point_id, recorded_at, latitude, longitude, accuracy_meters, created_at) "
            + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?) ON CONFLICT (employee_id, point_id) DO NOTHING";

    private static final String INSERT_MOCK = "INSERT INTO t_anomaly (id, tenant_id, employee_id, track_point_id, type, recorded_at, created_at) "
            + "VALUES (?, ?, ?, ?, 'MOCK_LOCATION', ?, ?)";
    private static final String INSERT_JUMPS = "INSERT INTO t_anomaly (id, tenant_id, employee_id, track_point_id, type, recorded_at, speed_kmh, created_at) "
            + "SELECT gen_random_uuid(), tenant_id, employee_id, id, 'JUMP', recorded_at, meters / NULLIF(secs, 0) * 3.6, ? FROM ("
            + "SELECT id, tenant_id, employee_id, recorded_at, accuracy_meters + LAG(accuracy_meters) OVER w AS slack, "
            + "EXTRACT(EPOCH FROM recorded_at - LAG(recorded_at) OVER w) AS secs, "
            + "ST_Distance(CAST(ST_SetSRID(ST_MakePoint(longitude, latitude), 4326) AS geography), "
            + "CAST(ST_SetSRID(ST_MakePoint(LAG(longitude) OVER w, LAG(latitude) OVER w), 4326) AS geography)) AS meters "
            + "FROM t_track_point WHERE tenant_id = ? AND attendance_id = ? WINDOW w AS (ORDER BY recorded_at, id)) p "
            + "WHERE meters > slack AND meters / NULLIF(secs, 0) * 3.6 > ? ON CONFLICT (track_point_id, type) DO NOTHING";

    private final JdbcTemplate jdbc;
    private final TrackPointRepository trackPointRepository;
    private final AttendanceRepository attendanceRepository;
    private final EmployeeRepository employeeRepository;
    private final EmployeeScope employeeScope;
    private final CurrentUser currentUser;
    private final Clock clock;
    @Value("${app.anomaly.jump-speed-kmh}")
    private double jumpSpeedKmh;

    @Override
    @Transactional
    public TrackBatchResponse record(TrackBatchRequest request) {
        Employee self = employeeRepository.findByUserId(currentUser.get().getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, Constant.NO_PROFILE));
        LocalDateTime now = LocalDateTime.now(clock);
        LocalDateTime latestAllowed = now.plusMinutes(Constant.TRACK_FUTURE_SKEW_MINUTES);
        ZoneId zone = clock.getZone();

        List<TrackPointRequest> plausible = request.points().stream()
                .filter(p -> !local(p, zone).isAfter(latestAllowed))
                .toList();
        int rejected = request.points().size() - plausible.size();
        if (plausible.isEmpty()) {
            return new TrackBatchResponse(0, 0, rejected);
        }
        LocalDateTime from = plausible.stream().map(p -> local(p, zone)).min(Comparator.naturalOrder()).orElseThrow();
        LocalDateTime to = plausible.stream().map(p -> local(p, zone)).max(Comparator.naturalOrder()).orElseThrow();
        List<Attendance> sessions = attendanceRepository.overlapping(self.getId(), from, to);

        int accepted = 0;
        int duplicate = 0;
        Set<UUID> touched = new HashSet<>();
        for (TrackPointRequest p : plausible) {
            LocalDateTime at = local(p, zone);
            Attendance session = sessions.stream()
                    .filter(s -> !s.getCheckInAt().isAfter(at) && (s.getCheckOutAt() == null || !s.getCheckOutAt().isBefore(at)))
                    .findFirst().orElse(null);
            if (session == null) {
                rejected++;
                continue;
            }
            UUID id = UUID.randomUUID();
            int inserted = jdbc.update(INSERT, id, self.getTenantId(), self.getId(), session.getId(), p.pointId(),
                    at, p.latitude(), p.longitude(), p.accuracyMeters(), now);
            if (inserted == 1) {
                accepted++;
                touched.add(session.getId());
                if (Boolean.TRUE.equals(p.mock())) {
                    jdbc.update(INSERT_MOCK, UUID.randomUUID(), self.getTenantId(), self.getId(), id, at, now);
                }
            } else {
                duplicate++;
            }
        }
        for (UUID sessionId : touched) {
            jdbc.update(INSERT_JUMPS, now, self.getTenantId(), sessionId, jumpSpeedKmh);
        }
        return new TrackBatchResponse(accepted, duplicate, rejected);
    }

    @Override
    @Transactional(readOnly = true)
    public List<TrackPointResponse> latest() {
        UserAccount actor = currentUser.get();
        UUID tenantId = actor.getTenant().getId();
        LocalDateTime since = LocalDateTime.now(clock).minusHours(Constant.LATEST_WINDOW_HOURS);
        List<UUID> visible = employeeScope.visibleIds(actor);
        if (visible == null) {
            return trackPointRepository.latestForTenant(tenantId, since).stream().map(TrackPointResponse::from).toList();
        }
        if (visible.isEmpty()) {
            return List.of();
        }
        return trackPointRepository.latestForEmployees(tenantId, visible, since).stream().map(TrackPointResponse::from).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Page<TrackPointResponse> route(UUID employeeId, LocalDate date, Pageable pageable) {
        UserAccount actor = currentUser.get();
        UUID target = employeeId != null ? employeeId : employeeRepository.findByUserId(actor.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, Constant.EMPLOYEE_NOT_FOUND)).getId();
        List<UUID> visible = employeeScope.visibleIds(actor);
        boolean allowed = visible == null
                ? employeeRepository.findByIdAndTenantId(target, actor.getTenant().getId()).isPresent()
                : visible.contains(target);
        if (!allowed) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, Constant.EMPLOYEE_NOT_FOUND);
        }
        LocalDate day = date == null ? LocalDate.now(clock) : date;
        return trackPointRepository.route(actor.getTenant().getId(), target, day.atStartOfDay(), day.plusDays(1).atStartOfDay(), pageable)
                .map(TrackPointResponse::from);
    }

    private static LocalDateTime local(TrackPointRequest p, ZoneId zone) {
        return p.recordedAt().atZoneSameInstant(zone).toLocalDateTime();
    }
}
