package com.iqmalr.iqmalrhris;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class TargetIntegrationTest extends AbstractIntegrationTest {
    private static final double LAT = -6.2;
    private static final double LNG = 106.8;
    private static final ZoneId ZONE = ZoneId.of("Asia/Jakarta");

    private Map<String, Object> target(String employeeId, Object month, int visits) {
        Map<String, Object> m = new HashMap<>();
        m.put("employeeId", employeeId);
        m.put("month", month.toString());
        m.put("visits", visits);
        return m;
    }

    private String location(String token, String type) throws Exception {
        Map<String, Object> m = new HashMap<>();
        m.put("type", type);
        m.put("name", unique("Lok"));
        m.put("latitude", LAT);
        m.put("longitude", LNG);
        MvcResult r = call("POST", "/api/v1/locations", token, m);
        assertEquals(201, r.getResponse().getStatus());
        return body(r).at("/data/id").asText();
    }

    private JsonNode row(String token, String employeeId) throws Exception {
        for (JsonNode n : body(call("GET", "/api/v1/reports/summary", token, null)).get("data")) {
            if (n.get("employeeId").asText().equals(employeeId)) {
                return n;
            }
        }
        return null;
    }

    @Test
    void targetIsUpserted_andReportShowsAchievement() throws Exception {
        TenantFixture t = newTenant();
        location(t.adminToken(), "OFFICE");
        String name = unique("s");
        String id = newEmployee(t.adminToken(), name, "ROLE_SALES").get("id").asText();
        String sales = login(name, "password123");
        Map<String, Object> here = Map.of("latitude", LAT, "longitude", LNG, "accuracyMeters", 10);
        YearMonth month = YearMonth.now(ZONE);

        assertTrue(row(t.adminToken(), id).get("visitsTarget").isNull());
        assertTrue(row(t.adminToken(), id).get("achievementPercent").isNull());

        MvcResult set = call("PUT", "/api/v1/targets", t.adminToken(), target(id, month, 4));
        assertEquals(200, set.getResponse().getStatus());
        assertEquals(month.toString(), body(set).at("/data/month").asText());
        assertEquals(200, status("PUT", "/api/v1/targets", t.adminToken(), target(id, month.plusMonths(1), 9)));
        assertEquals(4, row(t.adminToken(), id).get("visitsTarget").asInt());
        assertEquals(0, row(t.adminToken(), id).get("achievementPercent").asInt());

        assertEquals(201, status("POST", "/api/v1/attendances/check-in", sales, here));
        String client = location(sales, "CLIENT");
        String visit = body(call("POST", "/api/v1/visits", sales, Map.of("locationId", client, "plannedDate", LocalDate.now(ZONE).toString()))).at("/data/id").asText();
        assertEquals(200, status("POST", "/api/v1/visits/" + visit + "/check-in", sales, here));
        assertEquals(200, status("POST", "/api/v1/visits/" + visit + "/complete", sales, Map.of("notes", "ok")));
        assertEquals(25, row(t.adminToken(), id).get("achievementPercent").asInt());

        assertEquals(200, status("PUT", "/api/v1/targets", t.adminToken(), target(id, month, 2)));
        assertEquals(2, row(sales, id).get("visitsTarget").asInt());
        assertEquals(50, row(sales, id).get("achievementPercent").asInt());
    }

    @Test
    void onlyAdminAndOwningManagerCanSetTargets() throws Exception {
        TenantFixture t = newTenant();
        TenantFixture other = newTenant();
        String mgrName = unique("mgr");
        JsonNode mgr = newEmployee(t.adminToken(), mgrName, "ROLE_MANAGER");
        String team = body(call("POST", "/api/v1/teams", t.adminToken(), Map.of("name", unique("Tim"), "managerId", mgr.get("id").asText()))).at("/data/id").asText();
        String mineName = unique("s");
        Map<String, Object> mineBody = employeeBody(mineName, "ROLE_SALES");
        mineBody.put("teamId", team);
        String mine = body(call("POST", "/api/v1/employees", t.adminToken(), mineBody)).at("/data/id").asText();
        String outsider = newEmployee(t.adminToken(), unique("s"), "ROLE_SALES").get("id").asText();
        String manager = login(mgrName, "password123");
        YearMonth month = YearMonth.now(ZONE);

        assertEquals(200, status("PUT", "/api/v1/targets", manager, target(mine, month, 5)));
        assertEquals(404, status("PUT", "/api/v1/targets", manager, target(outsider, month, 5)));
        assertEquals(404, status("PUT", "/api/v1/targets", manager, target(mgr.get("id").asText(), month, 5)));
        assertEquals(200, status("PUT", "/api/v1/targets", t.adminToken(), target(mgr.get("id").asText(), month, 5)));
        assertEquals(404, status("PUT", "/api/v1/targets", other.adminToken(), target(mine, month, 5)));
        assertEquals(403, status("PUT", "/api/v1/targets", login(mineName, "password123"), target(mine, month, 5)));

        assertEquals(400, status("PUT", "/api/v1/targets", t.adminToken(), target(mine, month, 0)));
        assertEquals(400, status("PUT", "/api/v1/targets", t.adminToken(), target(mine, "oops", 5)));
    }
}
