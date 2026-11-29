package com.swiftdispatch.gateway;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.test.context.TestPropertySource;

@SpringBootTest
@TestPropertySource(properties = {
    "eureka.client.register-with-eureka=false",
    "eureka.client.fetch-registry=false",
    "jwt.secret=SwiftDispatchSecretKeyForJWTAuthentication123456789SwiftDispatchSecretKey"
})
public class ApiGatewayRouteTests {

    @Autowired
    private ApplicationContext applicationContext;

    @Test
    @DisplayName("Test 1: API Gateway Context Loads with Route Definitions")
    void testContextLoads() {
        assertNotNull(applicationContext);
        assertTrue(applicationContext.containsBean("securityWebFilterChain"));
        assertTrue(applicationContext.containsBean("jwtDecoder"));
        assertTrue(applicationContext.containsBean("jwtClaimsHeaderFilter"));
    }
}
