package com.iqmalr.iqmalrhris;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class TrackingIntegrationTest extends AbstractIntegrationTest {
    private static final double LAT = -6.2;
    private static final double LNG = 106.8;
    private static final ZoneId ZONE = ZoneId.of("Asia/Jakarta");

    private Map<String, Object> pointAt(OffsetDateTime at, UUID id) {
        Map<String, Object> m = new HashMap<>();
        m.put("pointId", id.toString());
        m.put("recordedAt", at.toString());
        m.put("latitude", LAT + 0.0001);
        m.put("longitude", LNG);
        m.put("accuracyMeters", 12.0);
        return m;
    }

    private Map<String, Object> batch(Map<String, Object>... points) {
        return Map.of("points", List.of(points));
    }

    private void officeAt(TenantFixture t) throws Exception {
        Map<String, Object> m = new HashMap<>();
        m.put("type", "OFFICE");
        m.put("name", unique("Kantor"));
        m.put("latitude", LAT);
        m.put("longitude", LNG);
        assertEquals(201, status("POST", "/api/v1/locations", t.adminToken(), m));
    }

    private Map<String, Object> here() {
        return Map.of("latitude", LAT, "longitude", LNG, "accuracyMeters", 10);
    }

    @SuppressWarnings("unchecked")
    @Test
    void pointsAreAcceptedOnlyInsideASession_duplicatesIgnored_lateUploadAfterCheckOutAllowed() throws Exception {
        TenantFixture t = newTenant();
        officeAt(t);
        String name = unique("s");
        newUser(t.adminToken(), name, "ROLE_SALES");
        String sales = login(name, "password123");

        MvcResult noSession = call("POST", "/api/v1/tracking/points", sales, batch(pointAt(OffsetDateTime.now(ZONE), UUID.randomUUID())));
        assertEquals(200, noSession.getResponse().getStatus());
        assertEquals(1, body(noSession).at("/data/rejected").asInt());

        assertEquals(201, status("POST", "/api/v1/attendances/check-in", sales, here()));
        OffsetDateTime t1 = OffsetDateTime.now(ZONE);
        UUID a = UUID.randomUUID();
        UUID b = UUID.randomUUID();
        Map<String, Object> future = pointAt(t1.plusMinutes(10), UUID.randomUUID());
        Map<String, Object> before = pointAt(t1.minusDays(1), UUID.randomUUID());
        MvcResult first = call("POST", "/api/v1/tracking/points", sales, batch(pointAt(t1, a), pointAt(t1.plusSeconds(1), b), future, before));
        assertEquals(2, body(first).at("/data/accepted").asInt());
        assertEquals(2, body(first).at("/data/rejected").asInt());

        MvcResult again = call("POST", "/api/v1/tracking/points", sales, batch(pointAt(t1, a), pointAt(t1.plusSeconds(1), b)));
        assertEquals(0, body(again).at("/data/accepted").asInt());
        assertEquals(2, body(again).at("/data/duplicate").asInt());

        assertEquals(200, status("POST", "/api/v1/attendances/check-out", sales, here()));
        MvcResult late = call("POST", "/api/v1/tracking/points", sales, batch(pointAt(t1.plusNanos(1000), UUID.randomUUID())));
        assertEquals(1, body(late).at("/data/accepted").asInt());
        MvcResult afterOut = call("POST", "/api/v1/tracking/points", sales, batch(pointAt(OffsetDateTime.now(ZONE).plusMinutes(1), UUID.randomUUID())));
        assertEquals(1, body(afterOut).at("/data/rejected").asInt());
    }

    @SuppressWarnings("unchecked")
    @Test
    void validation_andProfileRequired() throws Exception {
        TenantFixture t = newTenant();
        String name = unique("s");
        newUser(t.adminToken(), name, "ROLE_SALES");
        String sales = login(name, "password123");
        assertEquals(400, status("POST", "/api/v1/tracking/points", sales, Map.of("points", List.of())));
        List<Map<String, Object>> many = new ArrayList<>();
        for (int i = 0; i < 101; i++) {
            many.add(pointAt(OffsetDateTime.now(ZONE), UUID.randomUUID()));
        }
        assertEquals(400, status("POST", "/api/v1/tracking/points", sales, Map.of("points", many)));
        Map<String, Object> bad = pointAt(OffsetDateTime.now(ZONE), UUID.randomUUID());
        bad.put("latitude", 95);
        assertEquals(400, status("POST", "/api/v1/tracking/points", sales, batch(bad)));
        assertEquals(403, status("POST", "/api/v1/tracking/points", t.adminToken(), batch(pointAt(OffsetDateTime.now(ZONE), UUID.randomUUID()))));
    }

    @SuppressWarnings("unchecked")
    @Test
    void latestAndRouteFollowVisibility() throws Exception {
        TenantFixture t = newTenant();
        TenantFixture other = newTenant();
        officeAt(t);
        String mgrName = unique("mgr");
        JsonNode mgr = newEmployee(t.adminToken(), mgrName, "ROLE_MANAGER");
        String team = body(call("POST", "/api/v1/teams", t.adminToken(), Map.of("name", unique("Tim"), "managerId", mgr.get("id").asText()))).at("/data/id").asText();
        String mineName = unique("s");
        Map<String, Object> mine = employeeBody(mineName, "ROLE_SALES");
        mine.put("teamId", team);
        JsonNode mineEmp = body(call("POST", "/api/v1/employees", t.adminToken(), mine)).get("data");
        String otherName = unique("s");
        JsonNode otherEmp = newEmployee(t.adminToken(), otherName, "ROLE_SALES");

        String salesMine = login(mineName, "password123");
        String salesOther = login(otherName, "password123");
        String manager = login(mgrName, "password123");
        for (String s : List.of(salesMine, salesOther)) {
            assertEquals(201, status("POST", "/api/v1/attendances/check-in", s, here()));
            OffsetDateTime at = OffsetDateTime.now(ZONE);
            assertEquals(200, status("POST", "/api/v1/tracking/points", s, batch(pointAt(at, UUID.randomUUID()), pointAt(at.plusSeconds(1), UUID.randomUUID()))));
        }

        assertEquals(403, status("GET", "/api/v1/tracking/latest", salesMine, null));
        MvcResult adminLatest = call("GET", "/api/v1/tracking/latest", t.adminToken(), null);
        assertEquals(2, body(adminLatest).get("data").size());
        MvcResult mgrLatest = call("GET", "/api/v1/tracking/latest", manager, null);
        assertEquals(1, body(mgrLatest).get("data").size());
        assertEquals(mineEmp.get("id").asText(), body(mgrLatest).at("/data/0/employeeId").asText());
        assertEquals(0, body(call("GET", "/api/v1/tracking/latest", other.adminToken(), null)).get("data").size());

        MvcResult ownRoute = call("GET", "/api/v1/tracking/route", salesMine, null);
        assertEquals(2, body(ownRoute).get("data").size());
        assertTrue(body(ownRoute).at("/data/0/recordedAt").asText().endsWith("+07:00"));
        String otherId = otherEmp.get("id").asText();
        assertEquals(404, status("GET", "/api/v1/tracking/route?employeeId=" + otherId, salesMine, null));
        assertEquals(404, status("GET", "/api/v1/tracking/route?employeeId=" + otherId, manager, null));
        assertEquals(2, body(call("GET", "/api/v1/tracking/route?employeeId=" + otherId, t.adminToken(), null)).get("data").size());
        assertEquals(404, status("GET", "/api/v1/tracking/route?employeeId=" + otherId, other.adminToken(), null));
        String yesterday = LocalDate.now(ZONE).minusDays(1).toString();
        assertEquals(0, body(call("GET", "/api/v1/tracking/route?date=" + yesterday, salesMine, null)).get("data").size());
    }
}
