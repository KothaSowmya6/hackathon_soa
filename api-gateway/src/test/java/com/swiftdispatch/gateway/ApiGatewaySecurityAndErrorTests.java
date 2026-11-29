package com.swiftdispatch.gateway;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.List;

import javax.crypto.SecretKey;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cloud.client.DefaultServiceInstance;
import org.springframework.cloud.client.discovery.ReactiveDiscoveryClient;
import org.springframework.context.ApplicationContext;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.server.ServerWebExchange;

import com.swiftdispatch.gateway.exception.GatewayGlobalErrorHandler;
import com.swiftdispatch.gateway.filter.JwtClaimsHeaderFilter;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@SpringBootTest
class ApiGatewaySecurityAndErrorTests {

    @Autowired
    private ApplicationContext applicationContext;

    @Autowired
    private ReactiveJwtDecoder jwtDecoder;

    @Autowired
    private JwtClaimsHeaderFilter jwtClaimsHeaderFilter;

    @Autowired
    private GatewayGlobalErrorHandler gatewayGlobalErrorHandler;

    @MockitoBean
    private ReactiveDiscoveryClient discoveryClient;

    @Value("${jwt.secret}")
    private String jwtSecret;

    private WebTestClient webTestClient;

    @BeforeEach
    void setUp() {
        webTestClient = WebTestClient.bindToApplicationContext(applicationContext)
                .configureClient()
                .build();

        when(discoveryClient.getInstances("AUTH-SERVICE"))
                .thenReturn(Flux.just(new DefaultServiceInstance("auth-1", "AUTH-SERVICE", "localhost", 8081, false)));
        when(discoveryClient.getInstances("SHIPMENT-SERVICE")).thenReturn(Flux.empty());
        when(discoveryClient.getInstances("TRACKING-SERVICE")).thenReturn(Flux.empty());
        when(discoveryClient.getInstances("NOTIFICATION-SERVICE")).thenReturn(Flux.empty());
        when(discoveryClient.getInstances("API-GATEWAY"))
                .thenReturn(Flux.just(new DefaultServiceInstance("gw-1", "API-GATEWAY", "localhost", 8080, false)));
    }

    private String signToken(io.jsonwebtoken.security.MacAlgorithm alg, long offsetMs) {
        SecretKey key = Keys.hmacShaKeyFor(jwtSecret.getBytes(StandardCharsets.UTF_8));
        return Jwts.builder()
                .subject("gateway@swiftdispatch.com")
                .claim("userId", 77L)
                .claim("role", "CUSTOMER")
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + offsetMs))
                .signWith(key, alg)
                .compact();
    }

    @Test
    @DisplayName("ReactiveJwtDecoder validates both HS256 and HS512 and rejects expired/tampered tokens")
    void jwtDecoder_ValidatesAlgorithmsAndRejectsInvalid() {
        Jwt hs256 = jwtDecoder.decode(signToken(Jwts.SIG.HS256, 3600_000)).block();
        assertNotNull(hs256);
        assertEquals("gateway@swiftdispatch.com", hs256.getSubject());

        Jwt hs512 = jwtDecoder.decode(signToken(Jwts.SIG.HS512, 3600_000)).block();
        assertNotNull(hs512);
        assertEquals("CUSTOMER", hs512.getClaimAsString("role"));

        String expired = signToken(Jwts.SIG.HS256, -10_000);
        assertThrows(BadJwtException.class, () -> jwtDecoder.decode(expired).block());
        assertThrows(BadJwtException.class, () -> jwtDecoder.decode("invalid.jwt.token").block());
    }

    @Test
    @DisplayName("JwtClaimsHeaderFilter strips spoofed headers and enriches valid JWT claims")
    void claimsFilter_StripsSpoofedAndEnrichesValid() {
        String validToken = signToken(Jwts.SIG.HS256, 3600_000);
        MockServerHttpRequest req = MockServerHttpRequest.get("/shipments")
                .header("Authorization", "Bearer " + validToken)
                .header("X-User-Role", "ADMIN")
                .header("X-Internal-Secret", "spoofed")
                .build();
        MockServerWebExchange exchange = MockServerWebExchange.from(req);

        final ServerWebExchange[] captured = new ServerWebExchange[1];
        jwtClaimsHeaderFilter.filter(exchange, ex -> {
            captured[0] = ex;
            return Mono.empty();
        }).block();

        assertNotNull(captured[0]);
        var headers = captured[0].getRequest().getHeaders();
        assertEquals(List.of("CUSTOMER"), headers.get("X-User-Role"));
        assertEquals(List.of("77"), headers.get("X-User-Id"));
        assertEquals(List.of("gateway@swiftdispatch.com"), headers.get("X-User-Email"));
        assertEquals(List.of("test-internal-secret"), headers.get("X-Internal-Secret"));
    }

    @Test
    @DisplayName("Gateway blocks protected endpoints without token (401), blocks internal endpoints (403), and serves /system/services")
    void gatewaySecurityEndpoints() {
        // Public /system/services returns 200
        webTestClient.get().uri("/system/services")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.totalCount").isEqualTo(6);

        // Protected /shipments without token -> 401 JSON
        webTestClient.get().uri("/shipments")
                .exchange()
                .expectStatus().isUnauthorized()
                .expectBody()
                .jsonPath("$.status").isEqualTo(401);

        // Protected /notifications without token -> 401 JSON
        webTestClient.get().uri("/notifications")
                .exchange()
                .expectStatus().isUnauthorized()
                .expectBody()
                .jsonPath("$.status").isEqualTo(401);

        // Internal endpoints blocked even with valid JWT -> 403 Forbidden
        String token = signToken(Jwts.SIG.HS256, 3600_000);
        webTestClient.post().uri("/notifications/internal")
                .header("Authorization", "Bearer " + token)
                .exchange()
                .expectStatus().isForbidden()
                .expectBody()
                .jsonPath("$.status").isEqualTo(403);
    }

    @Test
    @DisplayName("GatewayGlobalErrorHandler formats 503 Service Unavailable cleanly as JSON")
    void globalErrorHandler_ServiceUnavailable() {
        MockServerWebExchange exchange = MockServerWebExchange.from(MockServerHttpRequest.get("/shipments"));
        gatewayGlobalErrorHandler.handle(exchange, new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Offline")).block();

        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, exchange.getResponse().getStatusCode());
        String body = exchange.getResponse().getBodyAsString().block();
        assertNotNull(body);
        assertTrue(body.contains("\"status\":503"));
        assertTrue(body.contains("offline"));
    }
}
