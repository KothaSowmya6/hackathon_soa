package com.swiftdispatch.auth;

import static org.hamcrest.Matchers.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import com.swiftdispatch.auth.entity.User;
import com.swiftdispatch.auth.repository.UserRepository;
import com.swiftdispatch.auth.security.JwtService;

import org.springframework.security.crypto.password.PasswordEncoder;

@SpringBootTest
@Transactional
class AuthControllerAndSecurityTests {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    private MockMvc mockMvc;

    @BeforeEach
    void setup() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .build();
    }

    @Test
    @DisplayName("Register customer, login, and access /auth/me")
    void registerLoginAndMe_Success() throws Exception {
        String registerJson = """
                {
                  "name": "Test Customer",
                  "email": "cust_mvc@swiftdispatch.com",
                  "password": "Password@123",
                  "phone": "+919876543210",
                  "role": "CUSTOMER"
                }
                """;

        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value("cust_mvc@swiftdispatch.com"))
                .andExpect(jsonPath("$.role").value("CUSTOMER"))
                .andExpect(jsonPath("$.password").doesNotExist());

        String loginJson = """
                {
                  "email": "cust_mvc@swiftdispatch.com",
                  "password": "Password@123"
                }
                """;

        MvcResult loginResult = mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token", not(emptyString())))
                .andExpect(jsonPath("$.role").value("CUSTOMER"))
                .andReturn();

        String body = loginResult.getResponse().getContentAsString();
        String token = body.split("\"token\":\"")[1].split("\"")[0];

        mockMvc.perform(get("/auth/me")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("cust_mvc@swiftdispatch.com"));
    }

    @Test
    @DisplayName("Validation error on invalid email and short password returns 400")
    void register_InvalidInput_Returns400() throws Exception {
        String badJson = """
                {
                  "name": "A",
                  "email": "not-an-email",
                  "password": "123"
                }
                """;

        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(badJson))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.email").exists())
                .andExpect(jsonPath("$.errors.password").exists());
    }

    @Test
    @DisplayName("Self-registration as ADMIN returns 403 Forbidden")
    void register_AdminRole_Returns403() throws Exception {
        String adminRegJson = """
                {
                  "name": "Sneaky Admin",
                  "email": "sneaky@swiftdispatch.com",
                  "password": "Password@123",
                  "role": "ADMIN"
                }
                """;

        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(adminRegJson))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    @DisplayName("Missing or invalid JWT on /auth/me returns 401 JSON")
    void me_MissingOrInvalidToken_Returns401() throws Exception {
        mockMvc.perform(get("/auth/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        mockMvc.perform(get("/auth/me")
                        .header("Authorization", "Bearer invalid.jwt.token"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    @DisplayName("Role-based access: CUSTOMER gets 403 on /auth/users while ADMIN gets 200")
    void users_RoleBasedAccess() throws Exception {
        User customer = new User();
        customer.setName("Cust");
        customer.setEmail("cust_rbac@swiftdispatch.com");
        customer.setPassword(passwordEncoder.encode("Pass@123"));
        customer.setRole("CUSTOMER");
        customer.setActive(true);
        customer = userRepository.save(customer);

        User admin = new User();
        admin.setName("Admin");
        admin.setEmail("admin_rbac@swiftdispatch.com");
        admin.setPassword(passwordEncoder.encode("Pass@123"));
        admin.setRole("ADMIN");
        admin.setActive(true);
        admin = userRepository.save(admin);

        String custToken = jwtService.generateToken(customer);
        String adminToken = jwtService.generateToken(admin);

        mockMvc.perform(get("/auth/users")
                        .header("Authorization", "Bearer " + custToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        mockMvc.perform(get("/auth/users")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(2))));
    }

    @Test
    @DisplayName("Internal gateway headers require valid X-Internal-Secret")
    void internalHeaders_SecretValidation() throws Exception {
        User user = new User();
        user.setName("Header User");
        user.setEmail("hdr_user@swiftdispatch.com");
        user.setPassword(passwordEncoder.encode("Pass@123"));
        user.setRole("CUSTOMER");
        user.setActive(true);
        userRepository.save(user);

        mockMvc.perform(get("/auth/me")
                        .header("X-User-Email", "hdr_user@swiftdispatch.com")
                        .header("X-User-Role", "CUSTOMER")
                        .header("X-Internal-Secret", "wrong-secret"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/auth/me")
                        .header("X-User-Email", "hdr_user@swiftdispatch.com")
                        .header("X-User-Role", "CUSTOMER")
                        .header("X-Internal-Secret", "test-internal-secret"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("hdr_user@swiftdispatch.com"));
    }
}
