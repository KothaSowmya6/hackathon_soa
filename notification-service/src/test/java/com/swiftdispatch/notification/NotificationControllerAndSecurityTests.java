package com.swiftdispatch.notification;

import static org.hamcrest.Matchers.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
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

import com.swiftdispatch.notification.service.EmailService;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

@SpringBootTest
@Transactional
class NotificationControllerAndSecurityTests {

    @Autowired
    private WebApplicationContext context;

    @MockitoBean
    private EmailService emailService;

    @Value("${jwt.secret}")
    private String jwtSecret;

    private MockMvc mockMvc;

    @BeforeEach
    void setup() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .build();
        when(emailService.sendEmail(anyString(), anyString(), anyString())).thenReturn(false);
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
    @DisplayName("Internal REST creation, customer retrieval, isRead JSON field, and role enforcement")
    void notificationLifecycleAndSecurity() throws Exception {
        String custToken = tokenFor(30L, "c30@swiftdispatch.com", "CUSTOMER");
        String otherCustToken = tokenFor(31L, "c31@swiftdispatch.com", "CUSTOMER");
        String adminToken = tokenFor(1L, "admin@swiftdispatch.com", "ADMIN");

        String internalJson = """
                {
                  "customerId": 30,
                  "trackingNumber": "SDNTF300",
                  "notificationType": "SHIPMENT_CREATED",
                  "currentLocation": "Vijayawada Hub"
                }
                """;

        // Wrong internal secret -> 403
        mockMvc.perform(post("/notifications/internal")
                        .header("X-Internal-Secret", "invalid")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(internalJson))
                .andExpect(status().isForbidden());

        // Valid internal secret -> 201 with isRead=false
        MvcResult created = mockMvc.perform(post("/notifications/internal")
                        .header("X-Internal-Secret", "test-internal-secret")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(internalJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.isRead").value(false))
                .andExpect(jsonPath("$.notificationType").value("SHIPMENT_CREATED"))
                .andReturn();

        String body = created.getResponse().getContentAsString();
        String id = body.split("\"id\":")[1].split(",")[0].trim();

        // Customer gets own notifications -> 200
        mockMvc.perform(get("/notifications/customer/30")
                        .header("Authorization", "Bearer " + custToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].trackingNumber").value("SDNTF300"));

        // Other customer blocked -> 403
        mockMvc.perform(get("/notifications/customer/30")
                        .header("Authorization", "Bearer " + otherCustToken))
                .andExpect(status().isForbidden());

        // Customer blocked from GET /notifications (admin only) and POST /notifications -> 403
        mockMvc.perform(get("/notifications").header("Authorization", "Bearer " + custToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/notifications")
                        .header("Authorization", "Bearer " + custToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(internalJson))
                .andExpect(status().isForbidden());

        // Other customer cannot mark notification read -> 403
        mockMvc.perform(put("/notifications/" + id + "/read")
                        .header("Authorization", "Bearer " + otherCustToken))
                .andExpect(status().isForbidden());

        // Owner marks notification read -> 200 with isRead=true
        mockMvc.perform(put("/notifications/" + id + "/read")
                        .header("Authorization", "Bearer " + custToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.isRead").value(true));

        // Admin gets all notifications -> 200
        mockMvc.perform(get("/notifications").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(1))));

        // Unauthenticated -> 401
        mockMvc.perform(get("/notifications/customer/30"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        // Get by tracking number (canonical & legacy)
        mockMvc.perform(get("/notifications/tracking/SDNTF300")
                        .header("Authorization", "Bearer " + custToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));
        mockMvc.perform(get("/notifications/SDNTF300")
                        .header("Authorization", "Bearer " + custToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        // Mark all read for customer (other customer 403, owner 200)
        mockMvc.perform(put("/notifications/customer/30/read-all")
                        .header("Authorization", "Bearer " + otherCustToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(put("/notifications/customer/30/read-all")
                        .header("Authorization", "Bearer " + custToken))
                .andExpect(status().isOk());

        // Admin manual POST /notifications -> 201, duplicate -> 200
        String adminManualJson = """
                {
                  "customerId": 30,
                  "trackingNumber": "SDNTF301",
                  "notificationType": "IN_TRANSIT",
                  "currentLocation": "Guntur"
                }
                """;
        mockMvc.perform(post("/notifications")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(adminManualJson))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/notifications")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(adminManualJson))
                .andExpect(status().isOk());

        // Internal tracking event endpoint -> 201
        String eventJson = """
                {
                  "customerId": 30,
                  "trackingNumber": "SDNTF302",
                  "status": "DELIVERED",
                  "currentLocation": "Markapur"
                }
                """;
        mockMvc.perform(post("/notifications/internal/event")
                        .header("X-Internal-Secret", "test-internal-secret")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(eventJson))
                .andExpect(status().isCreated());

        // Non-existent notification -> 404
        mockMvc.perform(put("/notifications/999999/read")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNotFound());
    }
}
