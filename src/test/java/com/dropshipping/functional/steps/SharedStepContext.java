package com.dropshipping.functional.steps;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.UUID;

@Component
public class SharedStepContext {

    @Autowired
    private Environment environment;

    @Value("${security.jwt.secret}")
    private String jwtSecret;

    private UUID currentProviderUUID;
    private ResponseEntity<String> lastResponse;

    public void setCurrentProvider(UUID providerId) {
        this.currentProviderUUID = providerId;
    }

    public UUID getCurrentProvider() {
        return currentProviderUUID;
    }

    public void setLastResponse(ResponseEntity<String> response) {
        this.lastResponse = response;
    }

    public ResponseEntity<String> getLastResponse() {
        return lastResponse;
    }

    public HttpHeaders buildAuthHeaders() {
        SecretKey key = Keys.hmacShaKeyFor(jwtSecret.getBytes(StandardCharsets.UTF_8));
        String token = Jwts.builder()
                .subject(currentProviderUUID.toString())
                .expiration(new Date(System.currentTimeMillis() + 3600_000))
                .signWith(key)
                .compact();
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token);
        headers.setContentType(MediaType.APPLICATION_JSON);
        return headers;
    }

    public String baseUrl() {
        String port = environment.getProperty("local.server.port", "8080");
        return "http://localhost:" + port;
    }

    public ResponseEntity<String> exchange(HttpMethod method, String path) {
        return exchange(method, path, null);
    }

    public ResponseEntity<String> exchange(HttpMethod method, String path, String body) {
        RestClient.RequestBodySpec request = RestClient.builder()
                .baseUrl(baseUrl())
                .defaultStatusHandler(HttpStatusCode::isError, (req, res) -> {})
                .build()
                .method(method)
                .uri(path)
                .headers(headers -> headers.addAll(buildAuthHeaders()));

        if (body != null) {
            request.body(body);
        }

        return request.retrieve().toEntity(String.class);
    }
}
