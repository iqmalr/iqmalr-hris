package com.iqmalr.iqmalrhris;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.TestInstance;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.PostgreSQLContainer;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
public abstract class AbstractIntegrationTest {

    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>(org.testcontainers.utility.DockerImageName.parse("postgis/postgis:17-3.5").asCompatibleSubstituteFor("postgres"));
    static final GenericContainer<?> REDIS = new GenericContainer<>("redis:7").withExposedPorts(6379);

    static {
        POSTGRES.start();
        REDIS.start();
    }

    @DynamicPropertySource
    static void props(DynamicPropertyRegistry r) {
        r.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        r.add("spring.datasource.username", POSTGRES::getUsername);
        r.add("spring.datasource.password", POSTGRES::getPassword);
        r.add("spring.data.redis.host", REDIS::getHost);
        r.add("spring.data.redis.port", () -> REDIS.getMappedPort(6379));
    }

    @Autowired protected MockMvc mvc;
    @Autowired protected ObjectMapper json;

    private static final AtomicInteger SEQ = new AtomicInteger();

    protected static String unique(String prefix) {
        return prefix + "-" + SEQ.incrementAndGet() + "-" + UUID.randomUUID().toString().substring(0, 6);
    }

    private static MockHttpServletRequestBuilder withIp(MockHttpServletRequestBuilder b) {
        return b.with(req -> {
            req.setRemoteAddr("10.0." + (SEQ.incrementAndGet() % 250) + "." + (SEQ.get() % 250));
            return req;
        });
    }

    protected MvcResult call(String method, String path, String token, Object body) throws Exception {
        MockHttpServletRequestBuilder b = switch (method) {
            case "POST" -> post(path);
            case "PUT" -> put(path);
            case "DELETE" -> delete(path);
            case "PATCH" -> patch(path);
            default -> get(path);
        };
        b = withIp(b);
        if (token != null) {
            b.header("Authorization", "Bearer " + token);
        }
        if (body != null) {
            b.contentType(MediaType.APPLICATION_JSON).content(body instanceof String s ? s : json.writeValueAsString(body));
        }
        return mvc.perform(b).andReturn();
    }

    protected JsonNode body(MvcResult r) throws Exception {
        return json.readTree(r.getResponse().getContentAsString());
    }

    protected int status(String method, String path, String token, Object body) throws Exception {
        return call(method, path, token, body).getResponse().getStatus();
    }

    protected String login(String username, String password) throws Exception {
        MvcResult r = call("POST", "/api/v1/auth/login", null, Map.of("username", username, "password", password));
        if (r.getResponse().getStatus() != 200) {
            throw new IllegalStateException("login failed " + r.getResponse().getStatus() + " " + r.getResponse().getContentAsString());
        }
        return body(r).at("/data/accessToken").asText();
    }

    protected JsonNode loginData(String username, String password) throws Exception {
        MvcResult r = call("POST", "/api/v1/auth/login", null, Map.of("username", username, "password", password));
        if (r.getResponse().getStatus() != 200) {
            throw new IllegalStateException("login failed " + r.getResponse().getStatus() + " " + r.getResponse().getContentAsString());
        }
        return body(r).get("data");
    }

    protected String superAdminToken() throws Exception {
        return login("admin", "admin12345");
    }

    protected record TenantFixture(String id, String adminUsername, String adminToken) {
    }

    protected TenantFixture newTenant() throws Exception {
        String admin = unique("adm");
        MvcResult r = call("POST", "/api/v1/tenants", superAdminToken(), Map.of(
                "code", unique("T").toUpperCase(), "name", "Tenant", "adminUsername", admin, "adminPassword", "password123"));
        if (r.getResponse().getStatus() != 201) {
            throw new IllegalStateException("tenant create failed " + r.getResponse().getContentAsString());
        }
        return new TenantFixture(body(r).at("/data/id").asText(), admin, login(admin, "password123"));
    }

    protected Map<String, Object> employeeBody(String username, String role) {
        Map<String, Object> m = new java.util.HashMap<>();
        m.put("username", username);
        m.put("password", "password123");
        m.put("role", role);
        m.put("code", unique("E").toUpperCase());
        m.put("fullName", "Nama " + username);
        m.put("phone", "0812");
        m.put("joinDate", "2026-01-15");
        return m;
    }

    protected JsonNode newEmployee(String adminToken, String username, String role) throws Exception {
        MvcResult r = call("POST", "/api/v1/employees", adminToken, employeeBody(username, role));
        if (r.getResponse().getStatus() != 201) {
            throw new IllegalStateException("employee create failed " + r.getResponse().getContentAsString());
        }
        return body(r).get("data");
    }

    protected String newUser(String adminToken, String username, String role) throws Exception {
        return newEmployee(adminToken, username, role).get("userId").asText();
    }
}
