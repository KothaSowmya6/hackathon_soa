package com.swiftdispatch.shipment;

import static org.hamcrest.Matchers.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.nio.charset.StandardCharsets;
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
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import com.swiftdispatch.shipment.event.ShipmentEventPublisher;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

@SpringBootTest
@Transactional
class ShipmentControllerAndSecurityTests {

    @Autowired
    private WebApplicationContext context;

    @MockitoBean
    private ShipmentEventPublisher eventPublisher;

    @Value("${jwt.secret}")
    private String jwtSecret;

    private MockMvc mockMvc;

    @BeforeEach
    void setup() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .build();
        doNothing().when(eventPublisher).publishShipmentCreated(any());
        doNothing().when(eventPublisher).syncTrackingStatus(any(), any(), any());
        doNothing().when(eventPublisher).notifyShipmentStatus(any(), any(), any(), any());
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
    @DisplayName("Create, retrieve, cancel shipment and enforce customer isolation via MockMvc")
    void shipmentLifecycleAndSecurity() throws Exception {
        String custToken = tokenFor(21L, "cust21@swiftdispatch.com", "CUSTOMER");
        String otherCustToken = tokenFor(22L, "cust22@swiftdispatch.com", "CUSTOMER");
        String adminToken = tokenFor(1L, "admin@swiftdispatch.com", "ADMIN");

        String createJson = """
                {
                  "senderName": "Cust 21",
                  "senderAddress": "Vijayawada",
                  "senderPhone": "+919876543210",
                  "receiverName": "Dr. Sharma",
                  "receiverAddress": "Markapur",
                  "receiverPhone": "+919440012345",
                  "packageDescription": "Electronics",
                  "packageWeight": 2.5
                }
                """;

        MvcResult created = mockMvc.perform(post("/shipments")
                        .header("Authorization", "Bearer " + custToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.trackingNumber", startsWith("SD")))
                .andExpect(jsonPath("$.shipmentStatus").value("BOOKED"))
                .andReturn();

        String body = created.getResponse().getContentAsString();
        String id = body.split("\"id\":")[1].split(",")[0].trim();
        String tn = body.split("\"trackingNumber\":\"")[1].split("\"")[0];

        // Public tracking endpoint works without token
        mockMvc.perform(get("/shipments/tracking/" + tn))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.trackingNumber").value(tn));

        // Unauthenticated GET /shipments -> 401
        mockMvc.perform(get("/shipments"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        // Customer GET /shipments -> 403
        mockMvc.perform(get("/shipments").header("Authorization", "Bearer " + custToken))
                .andExpect(status().isForbidden());

        // Cross-customer IDOR -> 403
        mockMvc.perform(get("/shipments/" + id).header("Authorization", "Bearer " + otherCustToken))
                .andExpect(status().isForbidden());

        // Admin GET /shipments -> 200
        mockMvc.perform(get("/shipments").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(1))));

        // Customer cancels own BOOKED shipment -> 200 CANCELLED
        mockMvc.perform(put("/shipments/" + id + "/cancel")
                        .header("Authorization", "Bearer " + custToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.shipmentStatus").value("CANCELLED"));

        // Invalid shipment ID -> 404
        mockMvc.perform(get("/shipments/999999").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNotFound());

        // Customer gets own shipments -> 200, other customer -> 403
        mockMvc.perform(get("/shipments/customer/21").header("Authorization", "Bearer " + custToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(1))));
        mockMvc.perform(get("/shipments/customer/21").header("Authorization", "Bearer " + otherCustToken))
                .andExpect(status().isForbidden());

        // Admin updates shipment status -> 200
        mockMvc.perform(put("/shipments/" + id + "/status")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"IN_TRANSIT\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.shipmentStatus").value("IN_TRANSIT"));
    }

    @Test
    @DisplayName("Validation rejects invalid shipment weight and missing fields with 400")
    void createShipment_ValidationError_Returns400() throws Exception {
        String custToken = tokenFor(21L, "cust21@swiftdispatch.com", "CUSTOMER");
        String badJson = """
                {
                  "senderName": "",
                  "packageWeight": -5
                }
                """;

        mockMvc.perform(post("/shipments")
                        .header("Authorization", "Bearer " + custToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(badJson))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.senderName").exists())
                .andExpect(jsonPath("$.errors.packageWeight").exists());
    }

    @Test
    @DisplayName("Internal status sync endpoint requires X-Internal-Secret")
    void internalStatusSync_SecretCheck() throws Exception {
        mockMvc.perform(put("/shipments/internal/tracking/SDNONE/status")
                        .header("X-Internal-Secret", "wrong")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"IN_TRANSIT\"}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(put("/shipments/internal/tracking/SDNONE/status")
                        .header("X-Internal-Secret", "test-internal-secret")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"IN_TRANSIT\"}"))
                .andExpect(status().isOk());
    }
}
