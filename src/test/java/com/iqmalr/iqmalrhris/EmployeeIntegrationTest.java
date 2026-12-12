package com.iqmalr.iqmalrhris;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class EmployeeIntegrationTest extends AbstractIntegrationTest {

    private Set<String> ids(MvcResult r) throws Exception {
        Set<String> out = new HashSet<>();
        for (JsonNode n : body(r).get("data")) {
            out.add(n.get("id").asText());
        }
        return out;
    }

    private String newTeam(String adminToken, String managerEmployeeId) throws Exception {
        MvcResult r = call("POST", "/api/v1/teams", adminToken, Map.of("name", unique("Tim"), "managerId", managerEmployeeId));
        assertEquals(201, r.getResponse().getStatus());
        return body(r).at("/data/id").asText();
    }

    @Test
    void employeeIsCreatedWithAccount_codeUniquePerTenant() throws Exception {
        TenantFixture a = newTenant();
        TenantFixture b = newTenant();
        Map<String, Object> req = employeeBody(unique("u"), "ROLE_SALES");
        MvcResult created = call("POST", "/api/v1/employees", a.adminToken(), req);
        assertEquals(201, created.getResponse().getStatus());
        assertNotNull(login((String) req.get("username"), "password123"));

        Map<String, Object> sameCode = employeeBody(unique("u"), "ROLE_SALES");
        sameCode.put("code", req.get("code"));
        assertEquals(409, status("POST", "/api/v1/employees", a.adminToken(), sameCode));
        assertEquals(201, status("POST", "/api/v1/employees", b.adminToken(), sameCode));

        Map<String, Object> bad = employeeBody(unique("u"), "ROLE_SALES");
        bad.put("code", "bad code");
        assertEquals(400, status("POST", "/api/v1/employees", a.adminToken(), bad));
        bad = employeeBody(unique("u"), "ROLE_SALES");
        bad.remove("joinDate");
        assertEquals(400, status("POST", "/api/v1/employees", a.adminToken(), bad));
    }

    @Test
    void otherTenantEmployeesAreInvisible() throws Exception {
        TenantFixture a = newTenant();
        TenantFixture b = newTenant();
        JsonNode empA = newEmployee(a.adminToken(), unique("s"), "ROLE_SALES");
        String id = empA.get("id").asText();

        assertFalse(ids(call("GET", "/api/v1/employees?size=100", b.adminToken(), null)).contains(id));
        assertEquals(404, status("GET", "/api/v1/employees/" + id, b.adminToken(), null));
        assertEquals(404, status("PUT", "/api/v1/employees/" + id, b.adminToken(), Map.of("fullName", "X")));
    }

    @Test
    void managerSeesOnlyOwnTeam_salesSeesOnlySelf() throws Exception {
        TenantFixture t = newTenant();
        String mgrName = unique("mgr");
        JsonNode mgr = newEmployee(t.adminToken(), mgrName, "ROLE_MANAGER");
        JsonNode otherMgr = newEmployee(t.adminToken(), unique("mgr"), "ROLE_MANAGER");
        String team = newTeam(t.adminToken(), mgr.get("id").asText());
        String otherTeam = newTeam(t.adminToken(), otherMgr.get("id").asText());

        String salesName = unique("sales");
        Map<String, Object> inTeam = employeeBody(salesName, "ROLE_SALES");
        inTeam.put("teamId", team);
        JsonNode mine = body(call("POST", "/api/v1/employees", t.adminToken(), inTeam)).get("data");
        Map<String, Object> elsewhere = employeeBody(unique("sales"), "ROLE_SALES");
        elsewhere.put("teamId", otherTeam);
        JsonNode theirs = body(call("POST", "/api/v1/employees", t.adminToken(), elsewhere)).get("data");

        String mgrToken = login(mgrName, "password123");
        Set<String> seen = ids(call("GET", "/api/v1/employees?size=100", mgrToken, null));
        assertEquals(Set.of(mine.get("id").asText()), seen);
        assertEquals(200, status("GET", "/api/v1/employees/" + mine.get("id").asText(), mgrToken, null));
        assertEquals(404, status("GET", "/api/v1/employees/" + theirs.get("id").asText(), mgrToken, null));
        assertEquals(200, status("GET", "/api/v1/employees/me", mgrToken, null));
        MvcResult teams = call("GET", "/api/v1/teams", mgrToken, null);
        assertEquals(Set.of(team), ids(teams));

        String salesToken = login(salesName, "password123");
        assertEquals(403, status("GET", "/api/v1/employees", salesToken, null));
        assertEquals(403, status("GET", "/api/v1/teams", salesToken, null));
        assertEquals(200, status("GET", "/api/v1/employees/" + mine.get("id").asText(), salesToken, null));
        assertEquals(404, status("GET", "/api/v1/employees/" + theirs.get("id").asText(), salesToken, null));
        assertEquals(mine.get("id").asText(), body(call("GET", "/api/v1/employees/me", salesToken, null)).at("/data/id").asText());
        assertEquals(403, status("POST", "/api/v1/teams", salesToken, Map.of("name", "X", "managerId", mgr.get("id").asText())));
    }

    @Test
    void teamRules() throws Exception {
        TenantFixture t = newTenant();
        TenantFixture other = newTenant();
        JsonNode mgr = newEmployee(t.adminToken(), unique("mgr"), "ROLE_MANAGER");
        JsonNode sales = newEmployee(t.adminToken(), unique("s"), "ROLE_SALES");
        JsonNode foreignMgr = newEmployee(other.adminToken(), unique("mgr"), "ROLE_MANAGER");

        assertEquals(400, status("POST", "/api/v1/teams", t.adminToken(), Map.of("name", unique("Tim"), "managerId", sales.get("id").asText())));
        assertEquals(404, status("POST", "/api/v1/teams", t.adminToken(), Map.of("name", unique("Tim"), "managerId", foreignMgr.get("id").asText())));
        String name = unique("Tim");
        assertEquals(201, status("POST", "/api/v1/teams", t.adminToken(), Map.of("name", name, "managerId", mgr.get("id").asText())));
        assertEquals(409, status("POST", "/api/v1/teams", t.adminToken(), Map.of("name", name, "managerId", mgr.get("id").asText())));

        Map<String, Object> managerWithTeam = employeeBody(unique("m"), "ROLE_MANAGER");
        managerWithTeam.put("teamId", UUIDS.ZERO);
        assertEquals(400, status("POST", "/api/v1/employees", t.adminToken(), managerWithTeam));
        Map<String, Object> salesWrongTeam = employeeBody(unique("s"), "ROLE_SALES");
        salesWrongTeam.put("teamId", UUIDS.ZERO);
        assertEquals(404, status("POST", "/api/v1/employees", t.adminToken(), salesWrongTeam));
    }

    @Test
    void deactivatingEmployeeHidesIt_managerOfTeamCannotBeDeactivated() throws Exception {
        TenantFixture t = newTenant();
        JsonNode mgr = newEmployee(t.adminToken(), unique("mgr"), "ROLE_MANAGER");
        newTeam(t.adminToken(), mgr.get("id").asText());
        assertEquals(409, status("PATCH", "/api/v1/users/" + mgr.get("userId").asText() + "/deactivate", t.adminToken(), null));

        JsonNode sales = newEmployee(t.adminToken(), unique("s"), "ROLE_SALES");
        assertTrue(ids(call("GET", "/api/v1/employees?size=100", t.adminToken(), null)).contains(sales.get("id").asText()));
        assertEquals(200, status("PATCH", "/api/v1/users/" + sales.get("userId").asText() + "/deactivate", t.adminToken(), null));
        assertFalse(ids(call("GET", "/api/v1/employees?size=100", t.adminToken(), null)).contains(sales.get("id").asText()));
        assertEquals(404, status("GET", "/api/v1/employees/" + sales.get("id").asText(), t.adminToken(), null));
    }

    @Test
    void adminUpdatesProfileAndTeam() throws Exception {
        TenantFixture t = newTenant();
        JsonNode mgr = newEmployee(t.adminToken(), unique("mgr"), "ROLE_MANAGER");
        String team = newTeam(t.adminToken(), mgr.get("id").asText());
        JsonNode sales = newEmployee(t.adminToken(), unique("s"), "ROLE_SALES");

        Map<String, Object> upd = new java.util.HashMap<>();
        upd.put("fullName", "Nama Baru");
        upd.put("phone", "0899");
        upd.put("teamId", team);
        MvcResult r = call("PUT", "/api/v1/employees/" + sales.get("id").asText(), t.adminToken(), upd);
        assertEquals(200, r.getResponse().getStatus());
        assertEquals("Nama Baru", body(r).at("/data/fullName").asText());
        assertEquals(team, body(r).at("/data/teamId").asText());

        assertEquals(400, status("PUT", "/api/v1/employees/" + mgr.get("id").asText(), t.adminToken(), upd));
    }

    private static final class UUIDS {
        static final String ZERO = "00000000-0000-0000-0000-000000000000";
    }
}
