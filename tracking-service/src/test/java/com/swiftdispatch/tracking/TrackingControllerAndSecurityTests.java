package com.swiftdispatch.tracking;

import static org.hamcrest.Matchers.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.Date;

import javax.crypto.SecretKey;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import com.swiftdispatch.tracking.event.ShipmentCreatedEvent;
import com.swiftdispatch.tracking.event.TrackingEventPublisher;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

@SpringBootTest
@Transactional
class TrackingControllerAndSecurityTests {

    @Autowired
    private WebApplicationContext context;

    @MockitoBean
    private TrackingEventPublisher eventPublisher;

    @Value("${jwt.secret}")
    private String jwtSecret;

    private MockMvc mockMvc;

    @BeforeEach
    void setup() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .build();
        doNothing().when(eventPublisher).publishTrackingUpdated(any());
        doNothing().when(eventPublisher).syncShipmentStatus(any(), any());
    }

    private String tokenFor(Long userId, String email, String role) {
        SecretKey key = Keys.hmacShaKeyFor(jwtSecret.getBytes(StandardCharsets.UTF_8));
        return Jwts.builder()
                .subject(email)
                .claim("userId", userId)
                .claim("role", role)
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + 3600_000))
                .signWith(key, Jwts.SIG.HS256)
                .compact();
    }

    @Test
    @DisplayName("Internal init, public/customer tracking, agent GPS update, and role restrictions")
    void trackingControllerLifecycleAndSecurity() throws Exception {
        String custToken = tokenFor(10L, "c10@swiftdispatch.com", "CUSTOMER");
        String otherCustToken = tokenFor(99L, "c99@swiftdispatch.com", "CUSTOMER");
        String agentToken = tokenFor(4L, "agent@swiftdispatch.com", "DELIVERY_AGENT");

        String initJson = """
                {
                  "shipmentId": 100,
                  "trackingNumber": "SDMVC9001",
                  "customerId": 10,
                  "senderName": "Sender",
                  "senderAddress": "Vijayawada Hub",
                  "receiverName": "Receiver",
                  "receiverAddress": "Markapur",
                  "packageDescription": "Parcel",
                  "status": "BOOKED"
                }
                """;

        // Wrong internal secret -> 403
        mockMvc.perform(post("/tracking/internal/init")
                        .header("X-Internal-Secret", "bad-secret")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(initJson))
                .andExpect(status().isForbidden());

        // Valid internal secret -> 200
        mockMvc.perform(post("/tracking/internal/init")
                        .header("X-Internal-Secret", "test-internal-secret")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(initJson))
                .andExpect(status().isOk());

        // Owner customer retrieves tracking & history -> 200
        mockMvc.perform(get("/tracking/SDMVC9001")
                        .header("Authorization", "Bearer " + custToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.trackingNumber").value("SDMVC9001"))
                .andExpect(jsonPath("$.shipmentStatus").value("BOOKED"))
                .andExpect(jsonPath("$.history", hasSize(1)));

        // Other customer blocked -> 403
        mockMvc.perform(get("/tracking/SDMVC9001")
                        .header("Authorization", "Bearer " + otherCustToken))
                .andExpect(status().isForbidden());

        // Customer cannot post location -> 403
        String locJson = """
                {
                  "location": "Guntur Toll",
                  "latitude": 16.3067,
                  "longitude": 80.4365,
                  "checkpoint": "NH16",
                  "status": "IN_TRANSIT",
                  "description": "Passing Guntur"
                }
                """;
        mockMvc.perform(post("/tracking/SDMVC9001/location")
                        .header("Authorization", "Bearer " + custToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(locJson))
                .andExpect(status().isForbidden());

        // Unauthenticated cannot post location -> 401
        mockMvc.perform(post("/tracking/SDMVC9001/location")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(locJson))
                .andExpect(status().isUnauthorized());

        // Delivery agent updates location -> 200, history=2
        mockMvc.perform(post("/tracking/SDMVC9001/location")
                        .header("Authorization", "Bearer " + agentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(locJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.shipmentStatus").value("IN_TRANSIT"))
                .andExpect(jsonPath("$.history", hasSize(2)));

        // Missing tracking number -> 404
        mockMvc.perform(get("/tracking/SDNOTFOUND"))
                .andExpect(status().isNotFound());

        // Latest event & full history endpoints -> 200
        mockMvc.perform(get("/tracking/SDMVC9001/latest")
                        .header("Authorization", "Bearer " + custToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.trackingNumber").value("SDMVC9001"));

        mockMvc.perform(get("/tracking/SDMVC9001/history")
                        .header("Authorization", "Bearer " + custToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));

        // Delivery agent updates status -> 200
        mockMvc.perform(put("/tracking/SDMVC9001/status")
                        .header("Authorization", "Bearer " + agentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"OUT_FOR_DELIVERY\",\"description\":\"Out for delivery\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.shipmentStatus").value("OUT_FOR_DELIVERY"));

        // Internal status sync -> 200
        mockMvc.perform(post("/tracking/internal/SDMVC9001/status")
                        .header("X-Internal-Secret", "test-internal-secret")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"DELIVERED\",\"description\":\"Delivered\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.shipmentStatus").value("DELIVERED"));

        // Legacy POST /tracking as agent -> 200
        mockMvc.perform(post("/tracking")
                        .header("Authorization", "Bearer " + agentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"shipmentId\":100,\"trackingNumber\":\"SDMVC9001\",\"status\":\"DELIVERED\",\"location\":\"Markapur\"}"))
                .andExpect(status().isOk());
    }
}
