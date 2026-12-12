package com.iqmalr.iqmalrhris;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MvcResult;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class LocationIntegrationTest extends AbstractIntegrationTest {
    @Autowired JdbcTemplate jdbc;

    private Map<String, Object> body(String type) {
        Map<String, Object> m = new HashMap<>();
        m.put("type", type);
        m.put("name", unique("Lokasi"));
        m.put("address", "Jl. Contoh 1");
        m.put("latitude", -6.2);
        m.put("longitude", 106.8);
        return m;
    }

    private String idOf(MvcResult r) throws Exception {
        return body(r).at("/data/id").asText();
    }

    @Test
    void whoMayCreateAndChange() throws Exception {
        TenantFixture t = newTenant();
        newUser(t.adminToken(), "m-" + t.adminUsername(), "ROLE_MANAGER");
        newUser(t.adminToken(), "s-" + t.adminUsername(), "ROLE_SALES");
        String manager = login("m-" + t.adminUsername(), "password123");
        String sales = login("s-" + t.adminUsername(), "password123");

        MvcResult prospect = call("POST", "/api/v1/locations", sales, body("CLIENT"));
        assertEquals(201, prospect.getResponse().getStatus());
        assertEquals(100, body(prospect).at("/data/radiusMeters").asInt());
        assertEquals(403, status("POST", "/api/v1/locations", sales, body("OFFICE")));
        assertEquals(403, status("POST", "/api/v1/locations", manager, body("OFFICE")));
        MvcResult office = call("POST", "/api/v1/locations", t.adminToken(), body("OFFICE"));
        assertEquals(201, office.getResponse().getStatus());

        Map<String, Object> upd = new HashMap<>(body("CLIENT"));
        upd.remove("type");
        upd.put("radiusMeters", 250);
        assertEquals(403, status("PUT", "/api/v1/locations/" + idOf(prospect), sales, upd));
        assertEquals(200, status("PUT", "/api/v1/locations/" + idOf(prospect), manager, upd));
        assertEquals(403, status("PUT", "/api/v1/locations/" + idOf(office), manager, upd));
        assertEquals(200, status("PUT", "/api/v1/locations/" + idOf(office), t.adminToken(), upd));
        assertEquals(403, status("DELETE", "/api/v1/locations/" + idOf(prospect), sales, null));
        assertEquals(403, status("DELETE", "/api/v1/locations/" + idOf(office), manager, null));
    }

    @Test
    void everyoneReadsAllLocationsOfTheirTenant_otherTenantsSeeNothing() throws Exception {
        TenantFixture a = newTenant();
        TenantFixture b = newTenant();
        newUser(a.adminToken(), "s-" + a.adminUsername(), "ROLE_SALES");
        String sales = login("s-" + a.adminUsername(), "password123");
        String id = idOf(call("POST", "/api/v1/locations", a.adminToken(), body("OFFICE")));

        assertEquals(200, status("GET", "/api/v1/locations/" + id, sales, null));
        MvcResult list = call("GET", "/api/v1/locations?type=OFFICE&size=100", sales, null);
        assertEquals(1, body(list).get("data").size());
        assertEquals(0, body(call("GET", "/api/v1/locations?type=CLIENT", sales, null)).get("data").size());

        assertEquals(404, status("GET", "/api/v1/locations/" + id, b.adminToken(), null));
        assertEquals(0, body(call("GET", "/api/v1/locations", b.adminToken(), null)).get("data").size());
        assertEquals(404, status("DELETE", "/api/v1/locations/" + id, b.adminToken(), null));
        assertEquals(403, status("GET", "/api/v1/locations", superAdminToken(), null));
    }

    @Test
    void deleteIsSoftAndInputIsValidated() throws Exception {
        TenantFixture t = newTenant();
        String id = idOf(call("POST", "/api/v1/locations", t.adminToken(), body("CLIENT")));
        assertEquals(200, status("DELETE", "/api/v1/locations/" + id, t.adminToken(), null));
        assertEquals(404, status("GET", "/api/v1/locations/" + id, t.adminToken(), null));
        assertEquals(1, jdbc.queryForObject("SELECT count(*) FROM m_location WHERE id = ?::uuid AND deleted_at IS NOT NULL", Integer.class, id));

        Map<String, Object> bad = body("CLIENT");
        bad.put("latitude", 91);
        assertEquals(400, status("POST", "/api/v1/locations", t.adminToken(), bad));
        bad = body("CLIENT");
        bad.put("longitude", -181);
        assertEquals(400, status("POST", "/api/v1/locations", t.adminToken(), bad));
        bad = body("CLIENT");
        bad.put("radiusMeters", 5);
        assertEquals(400, status("POST", "/api/v1/locations", t.adminToken(), bad));
        bad = body("CLIENT");
        bad.remove("name");
        assertEquals(400, status("POST", "/api/v1/locations", t.adminToken(), bad));
    }

    @Test
    void postgisGeographyColumnIsDerivedFromCoordinates() throws Exception {
        TenantFixture t = newTenant();
        Map<String, Object> m = body("CLIENT");
        m.put("latitude", -6.2088);
        m.put("longitude", 106.8456);
        String id = idOf(call("POST", "/api/v1/locations", t.adminToken(), m));
        assertEquals("POINT(106.8456 -6.2088)", jdbc.queryForObject("SELECT ST_AsText(geog::geometry) FROM m_location WHERE id = ?::uuid", String.class, id));
        Boolean near = jdbc.queryForObject("SELECT ST_DWithin(geog, ST_SetSRID(ST_MakePoint(106.8457, -6.2088), 4326)::geography, 100) FROM m_location WHERE id = ?::uuid", Boolean.class, id);
        assertTrue(near);
    }
}
