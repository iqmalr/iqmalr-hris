package com.iqmalr.iqmalrhris;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class TenantIntegrationTest extends AbstractIntegrationTest {

    @Test
    void onlySuperAdminCreatesTenants_codeIsUnique() throws Exception {
        TenantFixture t = newTenant();
        Map<String, String> req = Map.of("code", unique("X").toUpperCase(), "name", "N", "adminUsername", unique("a"), "adminPassword", "password123");
        assertEquals(403, status("POST", "/api/v1/tenants", t.adminToken(), req));
        assertEquals(401, status("POST", "/api/v1/tenants", null, req));
        assertEquals(201, status("POST", "/api/v1/tenants", superAdminToken(), req));

        Map<String, String> dup = Map.of("code", req.get("code"), "name", "N", "adminUsername", unique("a"), "adminPassword", "password123");
        assertEquals(409, status("POST", "/api/v1/tenants", superAdminToken(), dup));
        MvcResult bad = call("POST", "/api/v1/tenants", superAdminToken(),
                Map.of("code", "lower case", "name", "N", "adminUsername", unique("a"), "adminPassword", "password123"));
        assertEquals(400, bad.getResponse().getStatus());
    }

    @Test
    void usersOfOtherTenantsAreInvisibleAndUntouchable() throws Exception {
        TenantFixture a = newTenant();
        TenantFixture b = newTenant();
        String salesA = unique("salesA");
        String idA = newUser(a.adminToken(), salesA, "ROLE_SALES");

        MvcResult list = call("GET", "/api/v1/users?size=100", b.adminToken(), null);
        assertEquals(200, list.getResponse().getStatus());
        for (var node : body(list).get("data")) {
            assertNotEquals(salesA, node.get("username").asText());
            assertEquals(b.id(), node.get("tenantId").asText());
        }
        assertEquals(404, status("PATCH", "/api/v1/users/" + idA + "/deactivate", b.adminToken(), null));
        assertEquals(404, status("PATCH", "/api/v1/users/" + idA + "/password", b.adminToken(), Map.of("newPassword", "newpassword1")));

        assertEquals(200, status("GET", "/api/v1/users", a.adminToken(), null));
        assertNotNull(login(salesA, "password123"));
    }

    @Test
    void userRules() throws Exception {
        TenantFixture t = newTenant();
        String salesName = unique("s");
        String salesId = newUser(t.adminToken(), salesName, "ROLE_SALES");
        String sales = login(salesName, "password123");

        assertEquals(403, status("POST", "/api/v1/users", sales, Map.of("username", unique("x"), "password", "password123", "role", "ROLE_SALES")));
        assertEquals(403, status("GET", "/api/v1/users", sales, null));
        assertEquals(400, status("POST", "/api/v1/users", t.adminToken(), Map.of("username", unique("x"), "password", "password123", "role", "ROLE_SUPER_ADMIN")));
        assertEquals(409, status("POST", "/api/v1/users", t.adminToken(), Map.of("username", salesName, "password", "password123", "role", "ROLE_SALES")));
        assertEquals(400, status("POST", "/api/v1/users", t.adminToken(), Map.of("username", unique("x"), "password", "short", "role", "ROLE_SALES")));

        TenantFixture other = newTenant();
        assertEquals(409, status("POST", "/api/v1/users", other.adminToken(), Map.of("username", salesName, "password", "password123", "role", "ROLE_SALES")));

        MvcResult me = call("GET", "/api/v1/users?size=100", t.adminToken(), null);
        String adminId = null;
        for (var node : body(me).get("data")) {
            if (node.get("username").asText().equals(t.adminUsername())) {
                adminId = node.get("id").asText();
            }
        }
        assertNotNull(adminId);
        assertEquals(409, status("PATCH", "/api/v1/users/" + adminId + "/deactivate", t.adminToken(), null));
        String second = unique("adm2");
        String secondId = newUser(t.adminToken(), second, "ROLE_ADMIN");
        String secondToken = login(second, "password123");
        assertEquals(200, status("PATCH", "/api/v1/users/" + adminId + "/deactivate", secondToken, null));
        assertEquals(409, status("PATCH", "/api/v1/users/" + secondId + "/deactivate", secondToken, null));

        assertEquals(400, status("PATCH", "/api/v1/users/" + salesId + "/password", sales, Map.of("oldPassword", "wrong", "newPassword", "newpassword1")));
        assertEquals(200, status("PATCH", "/api/v1/users/" + salesId + "/password", sales, Map.of("oldPassword", "password123", "newPassword", "newpassword1")));
        assertNotNull(login(salesName, "newpassword1"));
        assertEquals(403, status("PATCH", "/api/v1/users/" + secondId + "/password", sales, Map.of("oldPassword", "x", "newPassword", "newpassword2")));
        assertEquals(200, status("PATCH", "/api/v1/users/" + salesId + "/password", secondToken, Map.of("newPassword", "newpassword3")));
        assertNotNull(login(salesName, "newpassword3"));
    }
}
