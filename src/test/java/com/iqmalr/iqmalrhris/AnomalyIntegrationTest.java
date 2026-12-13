package com.iqmalr.iqmalrhris;

import com.fasterxml.jackson.databind.JsonNode;
import com.iqmalr.iqmalrhris.service.MaintenanceService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class AnomalyIntegrationTest extends AbstractIntegrationTest {
    private static final double LAT = -6.2;
    private static final double LNG = 106.8;
    private static final ZoneId ZONE = ZoneId.of("Asia/Jakarta");

    @Autowired MaintenanceService maintenance;

    private Map<String, Object> point(OffsetDateTime at, double lat, double accuracy) {
        Map<String, Object> m = new HashMap<>();
        m.put("pointId", UUID.randomUUID().toString());
        m.put("recordedAt", at.toString());
        m.put("latitude", lat);
        m.put("longitude", LNG);
        m.put("accuracyMeters", accuracy);
        return m;
    }

    private void officeAt(TenantFixture t) throws Exception {
        Map<String, Object> m = new HashMap<>();
        m.put("type", "OFFICE");
        m.put("name", unique("Kantor"));
        m.put("latitude", LAT);
        m.put("longitude", LNG);
        assertEquals(201, status("POST", "/api/v1/locations", t.adminToken(), m));
    }

    private String checkedInSales(TenantFixture t, String name) throws Exception {
        String sales = login(name, "password123");
        assertEquals(201, status("POST", "/api/v1/attendances/check-in", sales, Map.of("latitude", LAT, "longitude", LNG, "accuracyMeters", 10)));
        return sales;
    }

    private JsonNode anomalies(String token, String employeeId) throws Exception {
        return body(call("GET", "/api/v1/anomalies?employeeId=" + employeeId, token, null)).get("data");
    }

    @Test
    void jumpIsFlaggedOnce_jitterWithinAccuracyIsNot_andVisibilityFollowsScope() throws Exception {
        TenantFixture t = newTenant();
        TenantFixture other = newTenant();
        officeAt(t);
        String name = unique("s");
        String id = newEmployee(t.adminToken(), name, "ROLE_SALES").get("id").asText();
        String mgrName = unique("mgr");
        newEmployee(t.adminToken(), mgrName, "ROLE_MANAGER");
        String sales = checkedInSales(t, name);

        OffsetDateTime at = OffsetDateTime.now(ZONE);
        Map<String, Object> batch = Map.of("points", List.of(
                point(at, LAT, 10),
                point(at.plusSeconds(60), LAT + 0.1, 10),
                point(at.plusSeconds(120), LAT + 0.1001, 30),
                point(at.plusSeconds(121), LAT + 0.10055, 30),
                point(at.plusSeconds(122), LAT + 0.1010, 30)));
        assertEquals(200, status("POST", "/api/v1/tracking/points", sales, batch));
        assertEquals(200, status("POST", "/api/v1/tracking/points", sales, batch));

        JsonNode found = anomalies(t.adminToken(), id);
        assertEquals(1, found.size());
        assertEquals("JUMP", found.at("/0/type").asText());
        assertTrue(found.at("/0/speedKmh").asDouble() > 150);
        assertTrue(found.at("/0/recordedAt").asText().endsWith("+07:00"));

        assertEquals(403, status("GET", "/api/v1/anomalies", sales, null));
        String manager = login(mgrName, "password123");
        assertEquals(404, status("GET", "/api/v1/anomalies?employeeId=" + id, manager, null));
        assertEquals(0, body(call("GET", "/api/v1/anomalies", manager, null)).get("data").size());
        assertEquals(404, status("GET", "/api/v1/anomalies?employeeId=" + id, other.adminToken(), null));
        assertEquals(0, body(call("GET", "/api/v1/anomalies", other.adminToken(), null)).get("data").size());
    }

    @Test
    void mockFlagIsRecorded() throws Exception {
        TenantFixture t = newTenant();
        officeAt(t);
        String name = unique("s");
        String id = newEmployee(t.adminToken(), name, "ROLE_SALES").get("id").asText();
        String sales = checkedInSales(t, name);

        OffsetDateTime at = OffsetDateTime.now(ZONE);
        Map<String, Object> mocked = point(at, LAT, 10);
        mocked.put("mock", true);
        assertEquals(200, status("POST", "/api/v1/tracking/points", sales, Map.of("points", List.of(mocked, point(at.plusSeconds(1), LAT, 11)))));

        JsonNode found = anomalies(t.adminToken(), id);
        assertEquals(1, found.size());
        assertEquals("MOCK_LOCATION", found.at("/0/type").asText());
    }

    @Test
    void jobFlagsZeroAccuracyAndLongConstantRuns_onlyOnce() throws Exception {
        TenantFixture t = newTenant();
        officeAt(t);
        String constantName = unique("s");
        String constantId = newEmployee(t.adminToken(), constantName, "ROLE_SALES").get("id").asText();
        String zeroName = unique("s");
        String zeroId = newEmployee(t.adminToken(), zeroName, "ROLE_SALES").get("id").asText();
        String normalName = unique("s");
        String normalId = newEmployee(t.adminToken(), normalName, "ROLE_SALES").get("id").asText();
        String constantSales = checkedInSales(t, constantName);
        String normalSales = checkedInSales(t, normalName);
        String zeroSales = checkedInSales(t, zeroName);

        OffsetDateTime at = OffsetDateTime.now(ZONE);
        List<Map<String, Object>> constant = new ArrayList<>();
        List<Map<String, Object>> normal = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            constant.add(point(at.plusSeconds(i), LAT, 7));
            normal.add(point(at.plusSeconds(i), LAT, i < 9 ? 7 : 8));
        }
        assertEquals(200, status("POST", "/api/v1/tracking/points", constantSales, Map.of("points", constant)));
        assertEquals(200, status("POST", "/api/v1/tracking/points", normalSales, Map.of("points", normal)));
        assertEquals(200, status("POST", "/api/v1/tracking/points", zeroSales, Map.of("points", List.of(point(at, LAT, 0)))));

        maintenance.detectAccuracyAnomalies();
        maintenance.detectAccuracyAnomalies();

        assertEquals(1, anomalies(t.adminToken(), constantId).size());
        assertEquals("SUSPICIOUS_ACCURACY", anomalies(t.adminToken(), constantId).at("/0/type").asText());
        assertEquals(1, anomalies(t.adminToken(), zeroId).size());
        assertEquals(0, anomalies(t.adminToken(), normalId).size());
    }
}
