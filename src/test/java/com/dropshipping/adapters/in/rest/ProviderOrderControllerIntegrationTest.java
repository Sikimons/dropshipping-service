package com.dropshipping.adapters.in.rest;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import com.dropshipping.PostgresTestContainer;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.*;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.web.client.RestClient;
import org.testcontainers.junit.jupiter.Testcontainers;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Date;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@Testcontainers
@Sql(scripts = {"/db/fixtures/order-test-fixture.sql"}, executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD)
@Sql(scripts = "/db/cleanup.sql", executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD)
class ProviderOrderControllerIntegrationTest {

    @DynamicPropertySource
    static void configureDataSource(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", PostgresTestContainer.INSTANCE::getJdbcUrl);
        registry.add("spring.datasource.username", PostgresTestContainer.INSTANCE::getUsername);
        registry.add("spring.datasource.password", PostgresTestContainer.INSTANCE::getPassword);
    }

    @LocalServerPort
    private int port;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Value("${security.jwt.secret}")
    private String jwtSecret;

    private static final UUID PROVIDER_ID = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa");
    private static final String PENDING_ORDER_ID = "bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb";
    private static final String ACCEPTED_ORDER_ID = "cccccccc-cccc-cccc-cccc-cccccccccccc";
    private static final String REJECTED_ORDER_ID = "dddddddd-dddd-dddd-dddd-dddddddddddd";

    private HttpHeaders authHeaders;
    private RestClient restClient;

    @BeforeEach
    void setUp() {
        SecretKey key = Keys.hmacShaKeyFor(jwtSecret.getBytes(StandardCharsets.UTF_8));
        String token = Jwts.builder()
                .subject(PROVIDER_ID.toString())
                .expiration(new Date(System.currentTimeMillis() + 3600_000))
                .signWith(key)
                .compact();

        authHeaders = new HttpHeaders();
        authHeaders.setBearerAuth(token);
        authHeaders.setContentType(MediaType.APPLICATION_JSON);

        restClient = RestClient.builder()
                .baseUrl("http://localhost:" + port)
                .defaultStatusHandler(HttpStatusCode::isError, (req, res) -> {})
                .build();
    }

    @Test
    void getMyOrders_returnsHttp200WithOrders() {
        ResponseEntity<Object[]> response = restClient.get()
                .uri("/api/v1/providers/me/orders")
                .headers(h -> h.addAll(authHeaders))
                .retrieve()
                .toEntity(Object[].class);
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertTrue(response.getBody().length > 0);
    }

    @Test
    void acceptOrder_withValidFutureDate_returnsHttp200AndAcceptedStatus() {
        String futureDate = LocalDate.now().plusDays(10).toString();
        String body = "{\"estimatedDispatchDate\":\"" + futureDate + "\"}";
        ResponseEntity<Map> response = restClient.post()
                .uri("/api/v1/providers/me/orders/" + PENDING_ORDER_ID + "/accept")
                .headers(h -> h.addAll(authHeaders))
                .body(body)
                .retrieve()
                .toEntity(Map.class);
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals("ACCEPTED", response.getBody().get("status"));

        Integer auditCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM order_audit_log WHERE order_id = ?",
                Integer.class, UUID.fromString(PENDING_ORDER_ID));
        assertTrue(auditCount != null && auditCount > 0);
    }

    @Test
    void acceptOrder_withPastDate_returnsHttp400() {
        String body = "{\"estimatedDispatchDate\":\"2020-01-01\"}";
        ResponseEntity<Map> response = restClient.post()
                .uri("/api/v1/providers/me/orders/" + PENDING_ORDER_ID + "/accept")
                .headers(h -> h.addAll(authHeaders))
                .body(body)
                .retrieve()
                .toEntity(Map.class);
        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals("INVALID_DISPATCH_DATE", response.getBody().get("code"));
    }

    @Test
    void acceptOrder_onAlreadyAcceptedOrder_returnsHttp409() {
        String futureDate = LocalDate.now().plusDays(10).toString();
        String body = "{\"estimatedDispatchDate\":\"" + futureDate + "\"}";
        ResponseEntity<Map> response = restClient.post()
                .uri("/api/v1/providers/me/orders/" + ACCEPTED_ORDER_ID + "/accept")
                .headers(h -> h.addAll(authHeaders))
                .body(body)
                .retrieve()
                .toEntity(Map.class);
        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        assertEquals("INVALID_ORDER_STATE_TRANSITION", response.getBody().get("code"));
    }

    @Test
    void rejectOrder_withValidReason_returnsHttp200AndRejectedStatus() {
        String body = "{\"rejectionReason\":\"No contamos con stock disponible para la fecha solicitada.\"}";
        ResponseEntity<Map> response = restClient.post()
                .uri("/api/v1/providers/me/orders/" + PENDING_ORDER_ID + "/reject")
                .headers(h -> h.addAll(authHeaders))
                .body(body)
                .retrieve()
                .toEntity(Map.class);
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals("REJECTED", response.getBody().get("status"));
    }

    @Test
    void rejectOrder_withShortReason_returnsHttp400() {
        String body = "{\"rejectionReason\":\"Corto\"}";
        ResponseEntity<Map> response = restClient.post()
                .uri("/api/v1/providers/me/orders/" + PENDING_ORDER_ID + "/reject")
                .headers(h -> h.addAll(authHeaders))
                .body(body)
                .retrieve()
                .toEntity(Map.class);
        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals("INVALID_REJECTION_REASON", response.getBody().get("code"));
    }

    @Test
    void rejectOrder_onAlreadyRejectedOrder_returnsHttp409() {
        String body = "{\"rejectionReason\":\"Motivo válido de más de diez caracteres para rechazar.\"}";
        ResponseEntity<Map> response = restClient.post()
                .uri("/api/v1/providers/me/orders/" + REJECTED_ORDER_ID + "/reject")
                .headers(h -> h.addAll(authHeaders))
                .body(body)
                .retrieve()
                .toEntity(Map.class);
        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        assertEquals("INVALID_ORDER_STATE_TRANSITION", response.getBody().get("code"));
    }
}
