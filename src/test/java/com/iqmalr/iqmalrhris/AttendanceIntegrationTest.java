package com.iqmalr.iqmalrhris;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class AttendanceIntegrationTest extends AbstractIntegrationTest {
    private static final double LAT = -6.2;
    private static final double LNG = 106.8;
    private static final double INSIDE = 0.0003;
    private static final double OUTSIDE = 0.002;

    private Map<String, Object> point(double lat, double lng, double accuracy) {
        return Map.of("latitude", lat, "longitude", lng, "accuracyMeters", accuracy);
    }

    private String newLocation(String token, String type, double lat, double lng) throws Exception {
        Map<String, Object> m = new HashMap<>();
        m.put("type", type);
        m.put("name", unique("Lok"));
        m.put("latitude", lat);
        m.put("longitude", lng);
        m.put("radiusMeters", 100);
        MvcResult r = call("POST", "/api/v1/locations", token, m);
        assertEquals(201, r.getResponse().getStatus());
        return body(r).at("/data/id").asText();
    }

    private String tokenOf(TenantFixture t, String role) throws Exception {
        String name = unique("u");
        newUser(t.adminToken(), name, role);
        return login(name, "password123");
    }

    private Set<String> employeeIds(MvcResult r) throws Exception {
        Set<String> out = new HashSet<>();
        for (JsonNode n : body(r).get("data")) {
            out.add(n.get("employeeId").asText());
        }
        return out;
    }

    @Test
    void checkInNeedsOfficeRadius_oneOpenSessionAtATime_checkOutAnywhere() throws Exception {
        TenantFixture t = newTenant();
        String office = newLocation(t.adminToken(), "OFFICE", LAT, LNG);
        String sales = tokenOf(t, "ROLE_SALES");

        assertEquals(422, status("POST", "/api/v1/attendances/check-in", sales, point(LAT + OUTSIDE, LNG, 10)));
        assertEquals(422, status("POST", "/api/v1/attendances/check-in", sales, point(LAT + INSIDE, LNG, 150)));
        assertEquals(409, status("POST", "/api/v1/attendances/check-out", sales, point(LAT, LNG, 10)));

        MvcResult in = call("POST", "/api/v1/attendances/check-in", sales, point(LAT + INSIDE, LNG, 10));
        assertEquals(201, in.getResponse().getStatus());
        assertEquals(office, body(in).at("/data/checkInLocationId").asText());
        assertTrue(body(in).at("/data/checkInAt").asText().endsWith("+07:00"));
        assertTrue(body(in).at("/data/checkOutAt").isNull());
        assertEquals(409, status("POST", "/api/v1/attendances/check-in", sales, point(LAT, LNG, 10)));

        MvcResult out = call("POST", "/api/v1/attendances/check-out", sales, point(LAT + OUTSIDE, LNG, 20));
        assertEquals(200, out.getResponse().getStatus());
        assertFalse(body(out).at("/data/checkOutInOffice").asBoolean());
        assertFalse(body(out).at("/data/checkOutAt").isNull());

        assertEquals(201, status("POST", "/api/v1/attendances/check-in", sales, point(LAT, LNG, 10)));
        MvcResult inOffice = call("POST", "/api/v1/attendances/check-out", sales, point(LAT, LNG, 10));
        assertTrue(body(inOffice).at("/data/checkOutInOffice").asBoolean());
    }

    @Test
    void clientLocationsAndOtherTenantsOfficesDoNotCount() throws Exception {
        TenantFixture a = newTenant();
        TenantFixture b = newTenant();
        newLocation(a.adminToken(), "OFFICE", LAT, LNG);
        String sales = tokenOf(a, "ROLE_SALES");
        newLocation(sales, "CLIENT", -7.0, 107.0);
        assertEquals(422, status("POST", "/api/v1/attendances/check-in", sales, point(-7.0, 107.0, 10)));

        String salesB = tokenOf(b, "ROLE_SALES");
        assertEquals(422, status("POST", "/api/v1/attendances/check-in", salesB, point(LAT, LNG, 10)));
    }

    @Test
    void deletedOfficeNoLongerCounts_noProfileNoAttendance() throws Exception {
        TenantFixture t = newTenant();
        String office = newLocation(t.adminToken(), "OFFICE", LAT, LNG);
        String sales = tokenOf(t, "ROLE_SALES");
        assertEquals(200, status("DELETE", "/api/v1/locations/" + office, t.adminToken(), null));
        assertEquals(422, status("POST", "/api/v1/attendances/check-in", sales, point(LAT, LNG, 10)));

        assertEquals(403, status("POST", "/api/v1/attendances/check-in", t.adminToken(), point(LAT, LNG, 10)));
        assertEquals(403, status("POST", "/api/v1/attendances/check-in", superAdminToken(), point(LAT, LNG, 10)));
        assertEquals(400, status("POST", "/api/v1/attendances/check-in", sales, Map.of("latitude", 91, "longitude", LNG, "accuracyMeters", 10)));
    }

    @Test
    void historyVisibilityFollowsTeams() throws Exception {
        TenantFixture t = newTenant();
        newLocation(t.adminToken(), "OFFICE", LAT, LNG);
        String mgrName = unique("mgr");
        JsonNode mgr = newEmployee(t.adminToken(), mgrName, "ROLE_MANAGER");
        JsonNode otherMgr = newEmployee(t.adminToken(), unique("mgr"), "ROLE_MANAGER");
        String team = body(call("POST", "/api/v1/teams", t.adminToken(), Map.of("name", unique("Tim"), "managerId", mgr.get("id").asText()))).at("/data/id").asText();
        String otherTeam = body(call("POST", "/api/v1/teams", t.adminToken(), Map.of("name", unique("Tim"), "managerId", otherMgr.get("id").asText()))).at("/data/id").asText();

        String mineName = unique("s");
        Map<String, Object> mine = employeeBody(mineName, "ROLE_SALES");
        mine.put("teamId", team);
        JsonNode mineEmp = body(call("POST", "/api/v1/employees", t.adminToken(), mine)).get("data");
        String theirName = unique("s");
        Map<String, Object> theirs = employeeBody(theirName, "ROLE_SALES");
        theirs.put("teamId", otherTeam);
        JsonNode theirEmp = body(call("POST", "/api/v1/employees", t.adminToken(), theirs)).get("data");

        String salesMine = login(mineName, "password123");
        String salesTheirs = login(theirName, "password123");
        String manager = login(mgrName, "password123");
        assertEquals(201, status("POST", "/api/v1/attendances/check-in", salesMine, point(LAT, LNG, 10)));
        assertEquals(201, status("POST", "/api/v1/attendances/check-in", salesTheirs, point(LAT, LNG, 10)));
        assertEquals(201, status("POST", "/api/v1/attendances/check-in", manager, point(LAT, LNG, 10)));

        assertEquals(Set.of(mineEmp.get("id").asText()), employeeIds(call("GET", "/api/v1/attendances", salesMine, null)));
        assertEquals(Set.of(mineEmp.get("id").asText(), mgr.get("id").asText()), employeeIds(call("GET", "/api/v1/attendances", manager, null)));
        assertEquals(3, employeeIds(call("GET", "/api/v1/attendances", t.adminToken(), null)).size());
        assertEquals(Set.of(theirEmp.get("id").asText()), employeeIds(call("GET", "/api/v1/attendances?employeeId=" + theirEmp.get("id").asText(), t.adminToken(), null)));
        assertEquals(404, status("GET", "/api/v1/attendances?employeeId=" + theirEmp.get("id").asText(), salesMine, null));
        assertEquals(404, status("GET", "/api/v1/attendances?employeeId=" + theirEmp.get("id").asText(), manager, null));
        assertEquals(0, body(call("GET", "/api/v1/attendances?from=2999-01-01&to=2999-01-02", t.adminToken(), null)).get("data").size());
        assertEquals(400, status("GET", "/api/v1/attendances?from=not-a-date", t.adminToken(), null));
    }
}
