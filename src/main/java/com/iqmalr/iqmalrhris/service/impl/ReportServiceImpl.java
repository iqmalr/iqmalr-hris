package com.iqmalr.iqmalrhris.service.impl;

import com.iqmalr.iqmalrhris.constant.Constant;
import com.iqmalr.iqmalrhris.entity.UserAccount;
import com.iqmalr.iqmalrhris.model.response.ReportRowResponse;
import com.iqmalr.iqmalrhris.service.CurrentUser;
import com.iqmalr.iqmalrhris.service.EmployeeScope;
import com.iqmalr.iqmalrhris.service.ReportService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.sql.Timestamp;
import java.time.Clock;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ReportServiceImpl implements ReportService {
    private static final String SQL = """
            SELECT e.id, e.code, e.full_name,
                   COALESCE(a.days_present, 0), COALESCE(a.worked_minutes, 0),
                   COALESCE(v.total, 0), COALESCE(v.completed, 0), COALESCE(v.cancelled, 0), COALESCE(v.open, 0),
                   g.target, CAST(ROUND(COALESCE(v.completed, 0) * 100.0 / g.target) AS integer),
                   COALESCE(l.leave_days, 0)
            FROM m_employee e
            LEFT JOIN (
                SELECT employee_id,
                       COUNT(DISTINCT CAST(check_in_at AS date)) AS days_present,
                       CAST(SUM(EXTRACT(EPOCH FROM (check_out_at - check_in_at))) / 60 AS bigint) AS worked_minutes
                FROM t_attendance
                WHERE tenant_id = :tenantId AND check_in_at >= :start AND check_in_at < :end
                GROUP BY employee_id) a ON a.employee_id = e.id
            LEFT JOIN (
                SELECT employee_id,
                       COUNT(*) AS total,
                       COUNT(*) FILTER (WHERE status = 'COMPLETED') AS completed,
                       COUNT(*) FILTER (WHERE status = 'CANCELLED') AS cancelled,
                       COUNT(*) FILTER (WHERE status IN ('PLANNED', 'IN_PROGRESS')) AS open
                FROM t_visit
                WHERE tenant_id = :tenantId AND planned_date >= :from AND planned_date <= :to
                GROUP BY employee_id) v ON v.employee_id = e.id
            LEFT JOIN (
                SELECT employee_id, SUM(visits_target) AS target
                FROM t_target
                WHERE tenant_id = :tenantId AND month >= :monthFrom AND month <= :monthTo
                GROUP BY employee_id) g ON g.employee_id = e.id
            LEFT JOIN (
                SELECT r.employee_id, COUNT(*) AS leave_days
                FROM t_leave_request r
                CROSS JOIN LATERAL generate_series(GREATEST(r.start_date, :from), LEAST(r.end_date, :to), interval '1 day') AS d
                WHERE r.tenant_id = :tenantId AND r.status = 'APPROVED' AND r.start_date <= :to AND r.end_date >= :from
                  AND POSITION(CAST(CAST(EXTRACT(ISODOW FROM d) AS integer) AS text) IN :workDays) > 0
                GROUP BY r.employee_id) l ON l.employee_id = e.id
            WHERE e.tenant_id = :tenantId AND e.deleted_at IS NULL
            """;

    private final NamedParameterJdbcTemplate jdbc;
    private final EmployeeScope employeeScope;
    private final CurrentUser currentUser;
    private final Clock clock;

    @Override
    @Transactional(readOnly = true)
    public List<ReportRowResponse> summary(LocalDate from, LocalDate to) {
        LocalDate today = LocalDate.now(clock);
        LocalDate start = from == null ? today.withDayOfMonth(1) : from;
        LocalDate end = to == null ? today : to;
        if (end.isBefore(start) || ChronoUnit.DAYS.between(start, end) >= Constant.MAX_REPORT_DAYS) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, Constant.REPORT_RANGE_INVALID);
        }
        UserAccount actor = currentUser.get();
        List<UUID> visible = employeeScope.visibleIds(actor);
        if (visible != null && visible.isEmpty()) {
            return List.of();
        }
        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("tenantId", actor.getTenant().getId())
                .addValue("start", Timestamp.valueOf(start.atStartOfDay()))
                .addValue("end", Timestamp.valueOf(end.plusDays(1).atStartOfDay()))
                .addValue("from", java.sql.Date.valueOf(start))
                .addValue("to", java.sql.Date.valueOf(end))
                .addValue("monthFrom", java.sql.Date.valueOf(start.withDayOfMonth(1)))
                .addValue("workDays", actor.getTenant().getWorkDays())
                .addValue("monthTo", java.sql.Date.valueOf(end.withDayOfMonth(1)));
        String sql = SQL;
        if (visible != null) {
            sql += " AND e.id IN (:ids)";
            params.addValue("ids", visible);
        }
        return jdbc.query(sql + " ORDER BY e.full_name, e.code", params, (rs, i) -> new ReportRowResponse(
                rs.getObject(1, UUID.class), rs.getString(2), rs.getString(3),
                rs.getLong(4), rs.getLong(5), rs.getLong(6), rs.getLong(7), rs.getLong(8), rs.getLong(9),
                rs.getObject(10, Long.class), rs.getObject(11, Integer.class), rs.getLong(12)));
    }
}
