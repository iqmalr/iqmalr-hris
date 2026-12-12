package com.iqmalr.iqmalrhris;

import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;
import com.iqmalr.iqmalrhris.config.AdminSeeder;
import com.iqmalr.iqmalrhris.repository.UserAccountRepository;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Date;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class AuthIntegrationTest extends AbstractIntegrationTest {
    @Value("${iqmalrhris.secret-key}") String secret;
    @Autowired PasswordEncoder encoder;

    @Test
    void loginOk_wrongPasswordAndUnknownUserGiveSameMessage_deactivatedRejected() throws Exception {
        TenantFixture t = newTenant();
        assertFalse(t.adminToken().isBlank());

        MvcResult wrong = call("POST", "/api/v1/auth/login", null, Map.of("username", t.adminUsername(), "password", "wrong-pass"));
        MvcResult unknown = call("POST", "/api/v1/auth/login", null, Map.of("username", "ghost-user", "password", "wrong-pass"));
        assertEquals(401, wrong.getResponse().getStatus());
        assertEquals(401, unknown.getResponse().getStatus());
        assertEquals("Invalid credentials", body(wrong).get("message").asText());
        assertEquals(body(wrong).get("message").asText(), body(unknown).get("message").asText());

        String username = unique("victim");
        String id = newUser(t.adminToken(), username, "ROLE_SALES");
        assertEquals(200, status("PATCH", "/api/v1/users/" + id + "/deactivate", t.adminToken(), null));
        MvcResult deactivated = call("POST", "/api/v1/auth/login", null, Map.of("username", username, "password", "password123"));
        assertEquals(401, deactivated.getResponse().getStatus());
        assertEquals("Invalid credentials", body(deactivated).get("message").asText());
    }

    @Test
    void protectedEndpoints_401WithoutValidToken() throws Exception {
        assertEquals(401, status("GET", "/api/v1/users", null, null));
        assertEquals(401, status("GET", "/api/v1/users", "garbage.token.value", null));
        String expired = JWT.create().withSubject("admin").withClaim("role", "ROLE_SUPER_ADMIN")
                .withExpiresAt(new Date(System.currentTimeMillis() - 60_000)).sign(Algorithm.HMAC512(secret));
        assertEquals(401, status("GET", "/api/v1/users", expired, null));

        assertEquals(401, body(call("GET", "/api/v1/users", null, null)).get("statusCode").asInt());
    }

    @Test
    void loggedOutTokenIsRejected_andResponseDoesNotEchoToken() throws Exception {
        String token = newTenant().adminToken();
        assertEquals(200, status("GET", "/api/v1/users", token, null));
        MvcResult out = call("POST", "/api/v1/auth/logout", token, null);
        assertEquals(200, out.getResponse().getStatus());
        assertFalse(out.getResponse().getContentAsString().contains(token));
        assertEquals(401, status("GET", "/api/v1/users", token, null));
        assertEquals(401, status("POST", "/api/v1/auth/logout", null, null));
    }

    @Test
    void refreshRotatesAndIsSingleUse() throws Exception {
        TenantFixture t = newTenant();
        String refresh = loginData(t.adminUsername(), "password123").get("refreshToken").asText();

        MvcResult ok = call("POST", "/api/v1/auth/refresh", null, Map.of("refreshToken", refresh));
        assertEquals(200, ok.getResponse().getStatus());
        String newAccess = body(ok).at("/data/accessToken").asText();
        String newRefresh = body(ok).at("/data/refreshToken").asText();
        assertNotEquals(refresh, newRefresh);
        assertEquals(200, status("GET", "/api/v1/users", newAccess, null));

        assertEquals(401, status("POST", "/api/v1/auth/refresh", null, Map.of("refreshToken", refresh)));
        assertEquals(401, status("POST", "/api/v1/auth/refresh", null, Map.of("refreshToken", "garbage")));
        assertEquals(400, status("POST", "/api/v1/auth/refresh", null, Map.of("refreshToken", " ")));
        assertEquals(200, status("POST", "/api/v1/auth/refresh", null, Map.of("refreshToken", newRefresh)));
    }

    @Test
    void logoutWithRefreshTokenKillsIt() throws Exception {
        TenantFixture t = newTenant();
        var data = loginData(t.adminUsername(), "password123");
        String refresh = data.get("refreshToken").asText();
        assertEquals(200, status("POST", "/api/v1/auth/logout", data.get("accessToken").asText(), Map.of("refreshToken", refresh)));
        assertEquals(401, status("POST", "/api/v1/auth/refresh", null, Map.of("refreshToken", refresh)));
    }

    @Test
    void deactivatedUserLosesAccessAndRefreshAtOnce() throws Exception {
        TenantFixture t = newTenant();
        String name = unique("fired");
        String id = newUser(t.adminToken(), name, "ROLE_ADMIN");
        var data = loginData(name, "password123");
        String access = data.get("accessToken").asText();
        assertEquals(200, status("GET", "/api/v1/users", access, null));

        assertEquals(200, status("PATCH", "/api/v1/users/" + id + "/deactivate", t.adminToken(), null));
        MvcResult r = call("GET", "/api/v1/users", access, null);
        assertEquals(401, r.getResponse().getStatus());
        assertEquals("Account deactivated", body(r).get("message").asText());
        assertEquals(401, status("POST", "/api/v1/auth/refresh", null, Map.of("refreshToken", data.get("refreshToken").asText())));
    }

    @Test
    void registerEndpointsAreGone() throws Exception {
        assertEquals(401, status("POST", "/api/v1/auth/register", null, Map.of("username", "evil", "password", "password123")));
    }

    @Test
    void failedLoginsAreRateLimited() throws Exception {
        int last = 0;
        for (int i = 0; i < 6; i++) {
            last = mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/api/v1/auth/login")
                            .with(r -> {
                                r.setRemoteAddr("203.0.113.77");
                                return r;
                            })
                            .contentType("application/json").content("{\"username\":\"admin\",\"password\":\"bad-password\"}"))
                    .andReturn().getResponse().getStatus();
        }
        assertEquals(429, last);
    }

    @Test
    void seederFailsFastWhenNoUserAndNoCredentials() {
        UserAccountRepository empty = Mockito.mock(UserAccountRepository.class);
        Mockito.when(empty.count()).thenReturn(0L);
        AdminSeeder seeder = new AdminSeeder(empty, encoder);
        ReflectionTestUtils.setField(seeder, "username", "");
        ReflectionTestUtils.setField(seeder, "password", "");
        IllegalStateException e = assertThrows(IllegalStateException.class, () -> seeder.run(null));
        assertTrue(e.getMessage().contains("SUPER_ADMIN_USERNAME"));
    }
}
