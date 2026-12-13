package com.iqmalr.iqmalrhris;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MvcResult;

import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ReportIntegrationTest extends AbstractIntegrationTest {
    private static final double LAT = -6.2;
    private static final double LNG = 106.8;
    private static final double CLIENT_LAT = -6.25;
    private static final double CLIENT_LNG = 106.85;
    @Autowired JdbcTemplate jdbc;

    private static LocalDate today() {
        return LocalDate.now(ZoneId.of("Asia/Jakarta"));
    }

    private Map<String, Object> point(double lat, double lng) {
        return Map.of("latitude", lat, "longitude", lng, "accuracyMeters", 10);
    }

    private String location(String token, String type, double lat, double lng) throws Exception {
        Map<String, Object> m = new HashMap<>();
        m.put("type", type);
        m.put("name", unique("Lok"));
        m.put("latitude", lat);
        m.put("longitude", lng);
        MvcResult r = call("POST", "/api/v1/locations", token, m);
        assertEquals(201, r.getResponse().getStatus());
        return body(r).at("/data/id").asText();
    }

    private JsonNode row(MvcResult r, String employeeId) throws Exception {
        for (JsonNode n : body(r).get("data")) {
            if (n.get("employeeId").asText().equals(employeeId)) {
                return n;
            }
        }
        return null;
    }

    @Test
    void summaryCountsAttendanceAndVisits_scopedByRole() throws Exception {
        TenantFixture t = newTenant();
        TenantFixture other = newTenant();
        String office = location(t.adminToken(), "OFFICE", LAT, LNG);

        String mgrName = unique("mgr");
        JsonNode mgr = newEmployee(t.adminToken(), mgrName, "ROLE_MANAGER");
        String team = body(call("POST", "/api/v1/teams", t.adminToken(), Map.of("name", unique("Tim"), "managerId", mgr.get("id").asText()))).at("/data/id").asText();
        String aName = unique("a");
        Map<String, Object> aBody = employeeBody(aName, "ROLE_SALES");
        aBody.put("teamId", team);
        JsonNode a = body(call("POST", "/api/v1/employees", t.adminToken(), aBody)).get("data");
        String bName = unique("b");
        JsonNode b = newEmployee(t.adminToken(), bName, "ROLE_SALES");
        String salesA = login(aName, "password123");
        String salesB = login(bName, "password123");
        String manager = login(mgrName, "password123");

        assertEquals(201, status("POST", "/api/v1/attendances/check-in", salesA, point(LAT, LNG)));
        String client = location(salesA, "CLIENT", CLIENT_LAT, CLIENT_LNG);
        String v1 = body(call("POST", "/api/v1/visits", salesA, Map.of("locationId", client, "plannedDate", today().toString()))).at("/data/id").asText();
        String v2 = body(call("POST", "/api/v1/visits", salesA, Map.of("locationId", client, "plannedDate", today().toString()))).at("/data/id").asText();
        call("POST", "/api/v1/visits", salesA, Map.of("locationId", client, "plannedDate", today().plusDays(1).toString()));
        assertEquals(200, status("POST", "/api/v1/visits/" + v1 + "/check-in", salesA, point(CLIENT_LAT, CLIENT_LNG)));
        assertEquals(200, status("POST", "/api/v1/visits/" + v1 + "/complete", salesA, Map.of("notes", "ok")));
        assertEquals(200, status("POST", "/api/v1/visits/" + v2 + "/cancel", salesA, null));
        assertEquals(200, status("POST", "/api/v1/attendances/check-out", salesA, point(LAT, LNG)));

        LocalDateTime start = today().minusDays(2).atTime(8, 0);
        jdbc.update("INSERT INTO t_attendance (id, tenant_id, employee_id, check_in_at, check_in_latitude, check_in_longitude, check_in_accuracy_meters, check_in_location_id, check_out_at) "
                        + "VALUES (gen_random_uuid(), ?::uuid, ?::uuid, ?, 0, 0, 10, ?::uuid, ?)",
                t.id(), a.get("id").asText(), Timestamp.valueOf(start), office, Timestamp.valueOf(start.plusMinutes(90)));

        String range = "?from=" + today().minusDays(7) + "&to=" + today().plusDays(1);
        MvcResult admin = call("GET", "/api/v1/reports/summary" + range, t.adminToken(), null);
        assertEquals(200, admin.getResponse().getStatus());
        JsonNode rowA = row(admin, a.get("id").asText());
        assertEquals(2, rowA.get("daysPresent").asInt());
        assertEquals(90, rowA.get("workedMinutes").asInt());
        assertEquals(3, rowA.get("visitsTotal").asInt());
        assertEquals(1, rowA.get("visitsCompleted").asInt());
        assertEquals(1, rowA.get("visitsCancelled").asInt());
        assertEquals(1, rowA.get("visitsOpen").asInt());
        JsonNode rowB = row(admin, b.get("id").asText());
        assertEquals(0, rowB.get("daysPresent").asInt());
        assertEquals(0, rowB.get("visitsTotal").asInt());
        assertEquals(3, body(admin).get("data").size());

        MvcResult mgrReport = call("GET", "/api/v1/reports/summary" + range, manager, null);
        assertNotNull(row(mgrReport, a.get("id").asText()));
        assertNull(row(mgrReport, b.get("id").asText()));
        MvcResult own = call("GET", "/api/v1/reports/summary" + range, salesB, null);
        assertEquals(1, body(own).get("data").size());
        assertEquals(b.get("id").asText(), body(own).at("/data/0/employeeId").asText());
        assertEquals(0, body(call("GET", "/api/v1/reports/summary" + range, other.adminToken(), null)).get("data").size());

        MvcResult narrow = call("GET", "/api/v1/reports/summary?from=" + today().plusDays(1) + "&to=" + today().plusDays(2), t.adminToken(), null);
        assertEquals(0, row(narrow, a.get("id").asText()).get("daysPresent").asInt());
    }

    @Test
    void rangeAndAccessAreValidated() throws Exception {
        TenantFixture t = newTenant();
        assertEquals(400, status("GET", "/api/v1/reports/summary?from=2026-02-10&to=2026-02-01", t.adminToken(), null));
        assertEquals(400, status("GET", "/api/v1/reports/summary?from=2024-01-01&to=2026-01-01", t.adminToken(), null));
        assertEquals(400, status("GET", "/api/v1/reports/summary?from=oops", t.adminToken(), null));
        assertEquals(200, status("GET", "/api/v1/reports/summary", t.adminToken(), null));
        assertEquals(403, status("GET", "/api/v1/reports/summary", superAdminToken(), null));
        assertEquals(401, status("GET", "/api/v1/reports/summary", null, null));
    }
}
