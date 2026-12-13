package com.iqmalr.iqmalrhris;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.TemporalAdjusters;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class LeaveIntegrationTest extends AbstractIntegrationTest {
    private static final double LAT = -6.2;
    private static final double LNG = 106.8;

    private static LocalDate today() {
        return LocalDate.now(ZoneId.of("Asia/Jakarta"));
    }

    private static LocalDate monday(int weeksAhead) {
        return today().with(TemporalAdjusters.next(DayOfWeek.MONDAY)).plusWeeks(weeksAhead);
    }

    private JsonNode employee(TenantFixture t, String username, String role, LocalDate joinDate, String teamId) throws Exception {
        Map<String, Object> m = employeeBody(username, role);
        m.put("joinDate", joinDate.toString());
        if (teamId != null) {
            m.put("teamId", teamId);
        }
        MvcResult r = call("POST", "/api/v1/employees", t.adminToken(), m);
        assertEquals(201, r.getResponse().getStatus());
        return body(r).get("data");
    }

    private String typeId(String token, String name) throws Exception {
        for (JsonNode n : body(call("GET", "/api/v1/leave-types", token, null)).get("data")) {
            if (n.get("name").asText().equals(name)) {
                return n.get("id").asText();
            }
        }
        return null;
    }

    private Map<String, Object> leave(String typeId, LocalDate start, LocalDate end, String documentNote) {
        Map<String, Object> m = new HashMap<>();
        m.put("leaveTypeId", typeId);
        m.put("startDate", start.toString());
        m.put("endDate", end.toString());
        m.put("reason", "keperluan");
        if (documentNote != null) {
            m.put("documentNote", documentNote);
        }
        return m;
    }

    @Test
    void annualLeaveUsesBalance_andOnlyAnAdminOrOwningManagerDecides() throws Exception {
        TenantFixture t = newTenant();
        String name = unique("s");
        String id = employee(t, name, "ROLE_SALES", today().minusMonths(30), null).get("id").asText();
        String strangerName = unique("mgr");
        employee(t, strangerName, "ROLE_MANAGER", today().minusMonths(30), null);
        String sales = login(name, "password123");
        String stranger = login(strangerName, "password123");
        assertEquals(3, body(call("GET", "/api/v1/leave-types", sales, null)).get("data").size());
        String annual = typeId(sales, "Cuti Tahunan");

        JsonNode balance = body(call("GET", "/api/v1/leaves/balance", sales, null)).at("/data/0");
        assertTrue(balance.get("eligible").asBoolean());
        assertEquals(12, balance.get("remainingDays").asInt());

        MvcResult submitted = call("POST", "/api/v1/leaves", sales, leave(annual, monday(0), monday(0).plusDays(6), null));
        assertEquals(201, submitted.getResponse().getStatus());
        assertEquals(5, body(submitted).at("/data/days").asInt());
        assertEquals("PENDING", body(submitted).at("/data/status").asText());
        String leaveId = body(submitted).at("/data/id").asText();
        assertEquals(7, body(call("GET", "/api/v1/leaves/balance", sales, null)).at("/data/0/remainingDays").asInt());

        assertEquals(409, status("POST", "/api/v1/leaves", sales, leave(annual, monday(0).plusDays(2), monday(0).plusDays(3), null)));
        assertEquals(422, status("POST", "/api/v1/leaves", sales, leave(annual, monday(2), monday(2).plusDays(9), null)));

        assertEquals(403, status("POST", "/api/v1/leaves/" + leaveId + "/approve", sales, null));
        assertEquals(404, status("POST", "/api/v1/leaves/" + leaveId + "/approve", stranger, null));
        assertEquals(404, status("POST", "/api/v1/leaves/" + leaveId + "/approve", newTenant().adminToken(), null));
        MvcResult approved = call("POST", "/api/v1/leaves/" + leaveId + "/approve", t.adminToken(), Map.of("note", "ok"));
        assertEquals(200, approved.getResponse().getStatus());
        assertEquals("APPROVED", body(approved).at("/data/status").asText());
        assertTrue(body(approved).at("/data/decidedAt").asText().endsWith("+07:00"));
        assertEquals(409, status("POST", "/api/v1/leaves/" + leaveId + "/reject", t.adminToken(), null));
        assertEquals(409, status("POST", "/api/v1/leaves/" + leaveId + "/cancel", sales, null));

        String range = "?from=" + today() + "&to=" + today().plusDays(30);
        for (JsonNode row : body(call("GET", "/api/v1/reports/summary" + range, t.adminToken(), null)).get("data")) {
            assertEquals(row.get("employeeId").asText().equals(id) ? 5 : 0, row.get("leaveDays").asInt());
        }
        assertEquals(1, body(call("GET", "/api/v1/leaves?status=APPROVED&employeeId=" + id, t.adminToken(), null)).get("data").size());
        assertEquals(0, body(call("GET", "/api/v1/leaves?status=PENDING", sales, null)).get("data").size());
        assertEquals(0, body(call("GET", "/api/v1/leaves", stranger, null)).get("data").size());
    }

    @Test
    void rulesPerLeaveTypeAreEnforced() throws Exception {
        TenantFixture t = newTenant();
        String name = unique("s");
        employee(t, name, "ROLE_SALES", today().minusMonths(6), null);
        String sales = login(name, "password123");
        String annual = typeId(sales, "Cuti Tahunan");
        String sick = typeId(sales, "Sakit");
        String bereavement = typeId(sales, "Izin Duka");
        LocalDate saturday = monday(0).plusDays(5);

        assertEquals(422, status("POST", "/api/v1/leaves", sales, leave(annual, monday(0), monday(0), null)));
        assertFalse(body(call("GET", "/api/v1/leaves/balance", sales, null)).at("/data/0/eligible").asBoolean());
        assertEquals(422, status("POST", "/api/v1/leaves", sales, leave(sick, monday(0), monday(0), null)));
        assertEquals(201, status("POST", "/api/v1/leaves", sales, leave(sick, monday(0), monday(0), "Surat dr. Budi")));
        assertEquals(422, status("POST", "/api/v1/leaves", sales, leave(bereavement, monday(1), monday(1).plusDays(2), null)));
        assertEquals(201, status("POST", "/api/v1/leaves", sales, leave(bereavement, monday(1), monday(1).plusDays(1), null)));
        assertEquals(422, status("POST", "/api/v1/leaves", sales, leave(bereavement, saturday, saturday.plusDays(1), null)));
        assertEquals(400, status("POST", "/api/v1/leaves", sales, leave(bereavement, monday(3), monday(2), null)));
        assertEquals(404, status("POST", "/api/v1/leaves", sales, leave(typeId(newTenant().adminToken(), "Sakit"), monday(3), monday(3), "x")));
        assertEquals(403, status("POST", "/api/v1/leaves", t.adminToken(), leave(sick, monday(3), monday(3), "x")));
    }

    @Test
    void managerDecidesForTeamButNotForSelf_ownerCancelsWhilePending() throws Exception {
        TenantFixture t = newTenant();
        String mgrName = unique("mgr");
        JsonNode mgr = employee(t, mgrName, "ROLE_MANAGER", today().minusMonths(30), null);
        String team = body(call("POST", "/api/v1/teams", t.adminToken(), Map.of("name", unique("Tim"), "managerId", mgr.get("id").asText()))).at("/data/id").asText();
        String mineName = unique("s");
        employee(t, mineName, "ROLE_SALES", today().minusMonths(30), team);
        String otherName = unique("s");
        employee(t, otherName, "ROLE_SALES", today().minusMonths(30), null);
        String manager = login(mgrName, "password123");
        String mine = login(mineName, "password123");
        String other = login(otherName, "password123");
        String bereavement = typeId(mine, "Izin Duka");

        String first = body(call("POST", "/api/v1/leaves", mine, leave(bereavement, monday(0), monday(0), null))).at("/data/id").asText();
        assertEquals(404, status("POST", "/api/v1/leaves/" + first + "/cancel", other, null));
        assertEquals(200, status("POST", "/api/v1/leaves/" + first + "/cancel", mine, null));
        String second = body(call("POST", "/api/v1/leaves", mine, leave(bereavement, monday(0), monday(0), null))).at("/data/id").asText();
        MvcResult rejected = call("POST", "/api/v1/leaves/" + second + "/reject", manager, Map.of("note", "ramai"));
        assertEquals("REJECTED", body(rejected).at("/data/status").asText());

        String own = body(call("POST", "/api/v1/leaves", manager, leave(bereavement, monday(0), monday(0), null))).at("/data/id").asText();
        assertEquals(404, status("POST", "/api/v1/leaves/" + own + "/approve", manager, null));
        assertEquals(200, status("POST", "/api/v1/leaves/" + own + "/approve", t.adminToken(), null));
        assertEquals(3, body(call("GET", "/api/v1/leaves", manager, null)).get("data").size());
        assertEquals(2, body(call("GET", "/api/v1/leaves", mine, null)).get("data").size());
    }

    @Test
    void checkInIsBlockedOnApprovedLeave() throws Exception {
        TenantFixture t = newTenant();
        Map<String, Object> office = new HashMap<>();
        office.put("type", "OFFICE");
        office.put("name", unique("Kantor"));
        office.put("latitude", LAT);
        office.put("longitude", LNG);
        assertEquals(201, status("POST", "/api/v1/locations", t.adminToken(), office));
        String name = unique("s");
        employee(t, name, "ROLE_SALES", today().minusMonths(6), null);
        String sales = login(name, "password123");
        Map<String, Object> here = Map.of("latitude", LAT, "longitude", LNG, "accuracyMeters", 10);

        String id = body(call("POST", "/api/v1/leaves", sales, leave(typeId(sales, "Sakit"), today(), today().plusDays(2), "Surat dokter"))).at("/data/id").asText();
        assertEquals(201, status("POST", "/api/v1/attendances/check-in", sales, here));
        assertEquals(200, status("POST", "/api/v1/attendances/check-out", sales, here));
        assertEquals(200, status("POST", "/api/v1/leaves/" + id + "/approve", t.adminToken(), null));
        assertEquals(409, status("POST", "/api/v1/attendances/check-in", sales, here));
    }

    @Test
    void adminManagesLeaveTypes() throws Exception {
        TenantFixture t = newTenant();
        String name = unique("s");
        employee(t, name, "ROLE_SALES", today().minusMonths(6), null);
        String sales = login(name, "password123");
        Map<String, Object> wedding = new HashMap<>();
        wedding.put("name", "Cuti Menikah");
        wedding.put("maxDaysPerRequest", 3);

        assertEquals(403, status("POST", "/api/v1/leave-types", sales, wedding));
        MvcResult created = call("POST", "/api/v1/leave-types", t.adminToken(), wedding);
        assertEquals(201, created.getResponse().getStatus());
        String id = body(created).at("/data/id").asText();
        wedding.put("name", "cuti menikah");
        assertEquals(409, status("POST", "/api/v1/leave-types", t.adminToken(), wedding));
        wedding.put("maxDaysPerRequest", 0);
        assertEquals(400, status("POST", "/api/v1/leave-types", t.adminToken(), wedding));

        wedding.put("maxDaysPerRequest", 4);
        MvcResult updated = call("PUT", "/api/v1/leave-types/" + id, t.adminToken(), wedding);
        assertEquals(4, body(updated).at("/data/maxDaysPerRequest").asInt());
        assertEquals(404, status("PUT", "/api/v1/leave-types/" + id, newTenant().adminToken(), wedding));
        assertEquals(200, status("DELETE", "/api/v1/leave-types/" + id, t.adminToken(), null));
        assertEquals(3, body(call("GET", "/api/v1/leave-types", sales, null)).get("data").size());
        assertEquals(404, status("POST", "/api/v1/leaves", sales, leave(id, monday(0), monday(0), null)));
    }

    @Test
    void adminEditsWorkDays_andLeaveDaysFollow() throws Exception {
        TenantFixture t = newTenant();
        String name = unique("s");
        String id = employee(t, name, "ROLE_SALES", today().minusMonths(6), null).get("id").asText();
        String sales = login(name, "password123");
        String sick = typeId(sales, "Sakit");

        assertEquals(5, body(call("GET", "/api/v1/tenants/me/work-days", sales, null)).at("/data/workDays").size());
        Map<String, Object> sixDays = Map.of("workDays", java.util.List.of("SATURDAY", "MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY"));
        assertEquals(403, status("PUT", "/api/v1/tenants/me/work-days", sales, sixDays));
        assertEquals(400, status("PUT", "/api/v1/tenants/me/work-days", t.adminToken(), Map.of("workDays", java.util.List.of())));
        MvcResult updated = call("PUT", "/api/v1/tenants/me/work-days", t.adminToken(), sixDays);
        assertEquals(200, updated.getResponse().getStatus());
        assertEquals("SATURDAY", body(updated).at("/data/workDays/5").asText());

        MvcResult submitted = call("POST", "/api/v1/leaves", sales, leave(sick, monday(0), monday(0).plusDays(6), "Surat dokter"));
        assertEquals(6, body(submitted).at("/data/days").asInt());
        assertEquals(200, status("POST", "/api/v1/leaves/" + body(submitted).at("/data/id").asText() + "/approve", t.adminToken(), null));
        String range = "?from=" + today() + "&to=" + today().plusDays(30);
        for (JsonNode row : body(call("GET", "/api/v1/reports/summary" + range, t.adminToken(), null)).get("data")) {
            assertEquals(row.get("employeeId").asText().equals(id) ? 6 : 0, row.get("leaveDays").asInt());
        }
        assertEquals(5, body(call("GET", "/api/v1/tenants/me/work-days", newTenant().adminToken(), null)).at("/data/workDays").size());
    }
}
