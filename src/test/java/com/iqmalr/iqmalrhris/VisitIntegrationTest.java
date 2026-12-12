package com.iqmalr.iqmalrhris;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class VisitIntegrationTest extends AbstractIntegrationTest {
    private static final double LAT = -6.2;
    private static final double LNG = 106.8;
    private static final double CLIENT_LAT = -6.25;
    private static final double CLIENT_LNG = 106.85;
    private static final double INSIDE = 0.0003;

    private static LocalDate today() {
        return LocalDate.now(ZoneId.of("Asia/Jakarta"));
    }

    private Map<String, Object> point(double lat, double lng, double accuracy) {
        return Map.of("latitude", lat, "longitude", lng, "accuracyMeters", accuracy);
    }

    private String newLocation(String token, String type, double lat, double lng) throws Exception {
        Map<String, Object> m = new HashMap<>();
        m.put("type", type);
        m.put("name", unique("Lok"));
        m.put("latitude", lat);
        m.put("longitude", lng);
        MvcResult r = call("POST", "/api/v1/locations", token, m);
        assertEquals(201, r.getResponse().getStatus());
        return body(r).at("/data/id").asText();
    }

    private String plan(String token, String locationId, LocalDate date) throws Exception {
        MvcResult r = call("POST", "/api/v1/visits", token, Map.of("locationId", locationId, "plannedDate", date.toString()));
        assertEquals(201, r.getResponse().getStatus(), r.getResponse().getContentAsString());
        return body(r).at("/data/id").asText();
    }

    private String tokenOf(TenantFixture t, String name, String role) throws Exception {
        newUser(t.adminToken(), name, role);
        return login(name, "password123");
    }

    @Test
    void fullFlow_planCheckInCompleteWithNotes() throws Exception {
        TenantFixture t = newTenant();
        newLocationAsAdmin(t);
        String sales = tokenOf(t, unique("s"), "ROLE_SALES");
        String client = newLocation(sales, "CLIENT", CLIENT_LAT, CLIENT_LNG);
        String visit = plan(sales, client, today());

        assertEquals(409, status("POST", "/api/v1/visits/" + visit + "/check-in", sales, point(CLIENT_LAT, CLIENT_LNG, 10)));
        assertEquals(201, status("POST", "/api/v1/attendances/check-in", sales, point(LAT + INSIDE, LNG, 10)));

        assertEquals(422, status("POST", "/api/v1/visits/" + visit + "/check-in", sales, point(LAT, LNG, 10)));
        assertEquals(422, status("POST", "/api/v1/visits/" + visit + "/check-in", sales, point(CLIENT_LAT, CLIENT_LNG, 150)));
        MvcResult in = call("POST", "/api/v1/visits/" + visit + "/check-in", sales, point(CLIENT_LAT + INSIDE, CLIENT_LNG, 10));
        assertEquals(200, in.getResponse().getStatus());
        assertEquals("IN_PROGRESS", body(in).at("/data/status").asText());
        assertTrue(body(in).at("/data/checkInAt").asText().endsWith("+07:00"));

        String second = plan(sales, client, today());
        assertEquals(409, status("POST", "/api/v1/visits/" + second + "/check-in", sales, point(CLIENT_LAT, CLIENT_LNG, 10)));

        MvcResult done = call("POST", "/api/v1/visits/" + visit + "/complete", sales, Map.of("notes", "Tertarik paket B, follow up Senin"));
        assertEquals(200, done.getResponse().getStatus());
        assertEquals("COMPLETED", body(done).at("/data/status").asText());
        assertEquals("Tertarik paket B, follow up Senin", body(done).at("/data/notes").asText());
        assertEquals(409, status("POST", "/api/v1/visits/" + visit + "/complete", sales, Map.of("notes", "lagi")));
        assertEquals(409, status("POST", "/api/v1/visits/" + visit + "/cancel", sales, null));

        assertEquals(200, status("POST", "/api/v1/visits/" + second + "/cancel", sales, null));
        assertEquals(409, status("POST", "/api/v1/visits/" + second + "/check-in", sales, point(CLIENT_LAT, CLIENT_LNG, 10)));
    }

    private void newLocationAsAdmin(TenantFixture t) throws Exception {
        newLocation(t.adminToken(), "OFFICE", LAT, LNG);
    }

    @Test
    void planningRules() throws Exception {
        TenantFixture t = newTenant();
        TenantFixture other = newTenant();
        String office = newLocation(t.adminToken(), "OFFICE", LAT, LNG);
        String sales = tokenOf(t, unique("s"), "ROLE_SALES");
        String client = newLocation(sales, "CLIENT", CLIENT_LAT, CLIENT_LNG);
        String foreign = newLocation(other.adminToken(), "CLIENT", CLIENT_LAT, CLIENT_LNG);

        assertEquals(400, status("POST", "/api/v1/visits", sales, Map.of("locationId", office, "plannedDate", today().toString())));
        assertEquals(400, status("POST", "/api/v1/visits", sales, Map.of("locationId", client, "plannedDate", today().minusDays(1).toString())));
        assertEquals(404, status("POST", "/api/v1/visits", sales, Map.of("locationId", foreign, "plannedDate", today().toString())));
        assertEquals(403, status("POST", "/api/v1/visits", t.adminToken(), Map.of("locationId", client, "plannedDate", today().toString())));

        String tomorrow = plan(sales, client, today().plusDays(1));
        assertEquals(201, status("POST", "/api/v1/attendances/check-in", sales, point(LAT, LNG, 10)));
        assertEquals(422, status("POST", "/api/v1/visits/" + tomorrow + "/check-in", sales, point(CLIENT_LAT, CLIENT_LNG, 10)));
    }

    @Test
    void visibilityAndOwnership() throws Exception {
        TenantFixture t = newTenant();
        TenantFixture other = newTenant();
        String client = newLocation(t.adminToken(), "CLIENT", CLIENT_LAT, CLIENT_LNG);

        String mgrName = unique("mgr");
        JsonNode mgr = newEmployee(t.adminToken(), mgrName, "ROLE_MANAGER");
        String team = body(call("POST", "/api/v1/teams", t.adminToken(), Map.of("name", unique("Tim"), "managerId", mgr.get("id").asText()))).at("/data/id").asText();
        String mineName = unique("s");
        Map<String, Object> mine = employeeBody(mineName, "ROLE_SALES");
        mine.put("teamId", team);
        JsonNode mineEmp = body(call("POST", "/api/v1/employees", t.adminToken(), mine)).get("data");
        String salesMine = login(mineName, "password123");
        String salesOther = tokenOf(t, unique("s"), "ROLE_SALES");
        String manager = login(mgrName, "password123");

        String visit = plan(salesMine, client, today());
        plan(salesOther, client, today());

        assertEquals(200, status("GET", "/api/v1/visits/" + visit, manager, null));
        assertEquals(404, status("GET", "/api/v1/visits/" + visit, salesOther, null));
        assertEquals(404, status("POST", "/api/v1/visits/" + visit + "/cancel", salesOther, null));
        assertEquals(404, status("GET", "/api/v1/visits/" + visit, other.adminToken(), null));
        assertEquals(1, body(call("GET", "/api/v1/visits", manager, null)).get("data").size());
        assertEquals(1, body(call("GET", "/api/v1/visits", salesMine, null)).get("data").size());
        assertEquals(2, body(call("GET", "/api/v1/visits", t.adminToken(), null)).get("data").size());
        assertEquals(mineEmp.get("id").asText(), body(call("GET", "/api/v1/visits?employeeId=" + mineEmp.get("id").asText(), t.adminToken(), null)).at("/data/0/employeeId").asText());
        assertEquals(404, status("GET", "/api/v1/visits?employeeId=" + mineEmp.get("id").asText(), salesOther, null));
    }
}
