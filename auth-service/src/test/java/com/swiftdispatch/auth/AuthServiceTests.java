package com.swiftdispatch.auth;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import com.swiftdispatch.auth.dto.LoginRequest;
import com.swiftdispatch.auth.dto.LoginResponse;
import com.swiftdispatch.auth.dto.RegisterRequest;
import com.swiftdispatch.auth.dto.UserResponse;
import com.swiftdispatch.auth.entity.User;
import com.swiftdispatch.auth.repository.RoleRepository;
import com.swiftdispatch.auth.repository.UserRepository;
import com.swiftdispatch.auth.security.JwtService;
import com.swiftdispatch.auth.service.AuthService;

@ExtendWith(MockitoExtension.class)
public class AuthServiceTests {

    @Mock
    private UserRepository userRepository;

    @Mock
    private RoleRepository roleRepository;

    @Mock
    private JwtService jwtService;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private AuthService authService;

    private User sampleUser;

    @BeforeEach
    void setUp() {
        sampleUser = new User();
        sampleUser.setId(1L);
        sampleUser.setName("Laxmi Prasanna");
        sampleUser.setEmail("laxmi@swiftdispatch.com");
        sampleUser.setPassword("encodedPassword123");
        sampleUser.setPhone("+919876543210");
        sampleUser.setRole("CUSTOMER");
        sampleUser.setActive(true);
    }

    @Test
    @DisplayName("Test 1: Successful Registration")
    void testSuccessfulRegistration() {
        RegisterRequest request = new RegisterRequest(
                "Laxmi Prasanna", "laxmi@swiftdispatch.com", "Secret@123", "+919876543210", "CUSTOMER");

        when(userRepository.findByEmail("laxmi@swiftdispatch.com")).thenReturn(Optional.empty());
        when(passwordEncoder.encode("Secret@123")).thenReturn("encodedPassword123");
        when(userRepository.save(any(User.class))).thenReturn(sampleUser);

        UserResponse response = authService.register(request);

        assertNotNull(response);
        assertEquals("laxmi@swiftdispatch.com", response.getEmail());
        assertEquals("CUSTOMER", response.getRole());
        verify(userRepository, times(1)).save(any(User.class));
    }

    @Test
    @DisplayName("Test 2: Registration Fails When Email Exists")
    void testRegistrationEmailExists() {
        RegisterRequest request = new RegisterRequest(
                "Laxmi Prasanna", "laxmi@swiftdispatch.com", "Secret@123", "+919876543210", "CUSTOMER");

        when(userRepository.findByEmail("laxmi@swiftdispatch.com")).thenReturn(Optional.of(sampleUser));

        assertThrows(IllegalStateException.class, () -> authService.register(request));
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    @DisplayName("Test 3: Successful Login")
    void testSuccessfulLogin() {
        LoginRequest request = new LoginRequest("laxmi@swiftdispatch.com", "Secret@123");

        when(userRepository.findByEmail("laxmi@swiftdispatch.com")).thenReturn(Optional.of(sampleUser));
        when(passwordEncoder.matches("Secret@123", "encodedPassword123")).thenReturn(true);
        when(jwtService.generateToken(sampleUser)).thenReturn("sample.jwt.token");

        LoginResponse response = authService.login(request);

        assertNotNull(response);
        assertEquals("sample.jwt.token", response.getToken());
        assertEquals("CUSTOMER", response.getRole());
        assertEquals(1L, response.getId());
    }

    @Test
    @DisplayName("Test 4: Login Fails with Invalid Password")
    void testLoginInvalidPassword() {
        LoginRequest request = new LoginRequest("laxmi@swiftdispatch.com", "WrongPassword");

        when(userRepository.findByEmail("laxmi@swiftdispatch.com")).thenReturn(Optional.of(sampleUser));
        when(passwordEncoder.matches("WrongPassword", "encodedPassword123")).thenReturn(false);

        assertThrows(BadCredentialsException.class, () -> authService.login(request));
    }

    @Test
    @DisplayName("Test 5: Login Fails with Non-existent Email")
    void testLoginEmailNotFound() {
        LoginRequest request = new LoginRequest("nonexistent@swiftdispatch.com", "Password@123");

        when(userRepository.findByEmail("nonexistent@swiftdispatch.com")).thenReturn(Optional.empty());

        assertThrows(BadCredentialsException.class, () -> authService.login(request));
    }

    @Test
    @DisplayName("Test 6: JWT Token Validation and Expiration Logic")
    void testJwtTokenService() {
        JwtService realJwtService = new JwtService();
        ReflectionTestUtils.setField(realJwtService, "secretKey", "SwiftDispatchSecretKeyForJWTAuthentication123456789SwiftDispatchSecretKey");
        ReflectionTestUtils.setField(realJwtService, "expirationTime", 3600000L); // 1 hour

        String token = realJwtService.generateToken("user@example.com", "CUSTOMER", 5L, "Test User");
        assertNotNull(token);
        assertTrue(realJwtService.isTokenValid(token, "user@example.com"));
        assertEquals("CUSTOMER", realJwtService.extractRole(token));
        assertEquals(5L, realJwtService.extractUserId(token));
        assertFalse(realJwtService.isTokenExpired(token));
        assertFalse(realJwtService.isTokenValid("invalid.token.string", "user@example.com"));
    }
}
