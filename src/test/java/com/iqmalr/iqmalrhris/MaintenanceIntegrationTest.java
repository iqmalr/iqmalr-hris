package com.iqmalr.iqmalrhris;

import com.iqmalr.iqmalrhris.service.MaintenanceService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class MaintenanceIntegrationTest extends AbstractIntegrationTest {
    private static final double LAT = -6.2;
    private static final double LNG = 106.8;
    private static final ZoneId ZONE = ZoneId.of("Asia/Jakarta");

    @Autowired MaintenanceService maintenance;
    @Autowired JdbcTemplate jdbc;

    private Map<String, Object> here() {
        return Map.of("latitude", LAT, "longitude", LNG, "accuracyMeters", 10);
    }

    private String salesInTenantWithOffice() throws Exception {
        TenantFixture t = newTenant();
        Map<String, Object> office = new HashMap<>();
        office.put("type", "OFFICE");
        office.put("name", unique("Kantor"));
        office.put("latitude", LAT);
        office.put("longitude", LNG);
        assertEquals(201, status("POST", "/api/v1/locations", t.adminToken(), office));
        String name = unique("s");
        newUser(t.adminToken(), name, "ROLE_SALES");
        return login(name, "password123");
    }

    @Test
    void staleSessionIsClosedAndEmployeeCanCheckInAgain() throws Exception {
        String sales = salesInTenantWithOffice();
        assertEquals(201, status("POST", "/api/v1/attendances/check-in", sales, here()));
        String id = body(call("GET", "/api/v1/attendances", sales, null)).at("/data/0/id").asText();

        assertEquals(0, maintenance.closeStaleSessions());
        jdbc.update("UPDATE t_attendance SET check_in_at = check_in_at - interval '20 hours' WHERE id = ?::uuid", id);
        assertEquals(1, maintenance.closeStaleSessions());

        var row = body(call("GET", "/api/v1/attendances", sales, null)).at("/data/0");
        assertTrue(row.get("autoClosed").asBoolean());
        assertFalse(row.get("checkOutAt").isNull());
        assertTrue(row.get("checkOutLatitude").isNull());
        Long minutes = jdbc.queryForObject("SELECT CAST(EXTRACT(EPOCH FROM (check_out_at - check_in_at)) / 60 AS bigint) FROM t_attendance WHERE id = ?::uuid", Long.class, id);
        assertEquals(960L, minutes);
        assertEquals(0, maintenance.closeStaleSessions());
        assertEquals(201, status("POST", "/api/v1/attendances/check-in", sales, here()));
    }

    @Test
    void freshSessionStaysOpen_manualCheckOutIsNotAutoClosed() throws Exception {
        String sales = salesInTenantWithOffice();
        assertEquals(201, status("POST", "/api/v1/attendances/check-in", sales, here()));
        maintenance.closeStaleSessions();
        assertEquals(200, status("POST", "/api/v1/attendances/check-out", sales, here()));
        assertFalse(body(call("GET", "/api/v1/attendances", sales, null)).at("/data/0/autoClosed").asBoolean());
    }

    @Test
    void oldTrackPointsArePurged_recentOnesKept() throws Exception {
        String sales = salesInTenantWithOffice();
        assertEquals(201, status("POST", "/api/v1/attendances/check-in", sales, here()));
        OffsetDateTime at = OffsetDateTime.now(ZONE);
        UUID oldId = UUID.randomUUID();
        UUID recentId = UUID.randomUUID();
        for (UUID p : List.of(oldId, recentId)) {
            Map<String, Object> pt = new HashMap<>();
            pt.put("pointId", p.toString());
            pt.put("recordedAt", at.toString());
            pt.put("latitude", LAT);
            pt.put("longitude", LNG);
            pt.put("accuracyMeters", 9.0);
            assertEquals(200, status("POST", "/api/v1/tracking/points", sales, Map.of("points", List.of(pt))));
        }
        jdbc.update("UPDATE t_track_point SET recorded_at = recorded_at - interval '100 days' WHERE point_id = ?::uuid", oldId.toString());

        assertEquals(1, maintenance.purgeOldTrackPoints());
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM t_track_point WHERE point_id = ?::uuid", Integer.class, oldId.toString()));
        assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM t_track_point WHERE point_id = ?::uuid", Integer.class, recentId.toString()));
    }
}
