package com.swiftdispatch.auth;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import com.swiftdispatch.auth.dto.LoginRequest;
import com.swiftdispatch.auth.dto.RegisterRequest;
import com.swiftdispatch.auth.dto.UserResponse;
import com.swiftdispatch.auth.entity.User;
import com.swiftdispatch.auth.repository.RoleRepository;
import com.swiftdispatch.auth.repository.UserRepository;
import com.swiftdispatch.auth.security.JwtService;
import com.swiftdispatch.auth.service.AuthService;

@ExtendWith(MockitoExtension.class)
class AuthServiceExtendedTests {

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

    private User activeCustomer;

    @BeforeEach
    void setUp() {
        activeCustomer = new User();
        activeCustomer.setId(10L);
        activeCustomer.setName("Sowmya");
        activeCustomer.setEmail("sowmya@swiftdispatch.com");
        activeCustomer.setPassword("$2a$10$encoded");
        activeCustomer.setPhone("+919876543210");
        activeCustomer.setRole("CUSTOMER");
        activeCustomer.setActive(true);
    }

    @Test
    @DisplayName("Reject public self-registration with ADMIN role")
    void register_AdminRole_ThrowsAccessDenied() {
        RegisterRequest req = new RegisterRequest("Bad Admin", "admin2@swiftdispatch.com", "Pass@123", "+919000000000", "ADMIN");
        when(userRepository.findByEmail("admin2@swiftdispatch.com")).thenReturn(Optional.empty());

        assertThrows(AccessDeniedException.class, () -> authService.register(req));
        verify(userRepository, never()).save(any());
    }

    @Test
    @DisplayName("Reject invalid role during registration")
    void register_InvalidRole_ThrowsIllegalArgument() {
        RegisterRequest req = new RegisterRequest("User", "user@swiftdispatch.com", "Pass@123", "+919000000000", "SUPERUSER");
        when(userRepository.findByEmail("user@swiftdispatch.com")).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> authService.register(req));
        verify(userRepository, never()).save(any());
    }

    @Test
    @DisplayName("Blank role defaults to CUSTOMER")
    void register_BlankRole_DefaultsToCustomer() {
        RegisterRequest req = new RegisterRequest("User", "  USER@SwiftDispatch.com ", "Pass@123", "+919000000000", "  ");
        when(userRepository.findByEmail("user@swiftdispatch.com")).thenReturn(Optional.empty());
        when(passwordEncoder.encode("Pass@123")).thenReturn("hashed");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(99L);
            return u;
        });

        UserResponse res = authService.register(req);

        assertEquals("CUSTOMER", res.getRole());
        assertEquals("user@swiftdispatch.com", res.getEmail());
    }

    @Test
    @DisplayName("Inactive account cannot login")
    void login_InactiveUser_ThrowsBadCredentials() {
        activeCustomer.setActive(false);
        when(userRepository.findByEmail("sowmya@swiftdispatch.com")).thenReturn(Optional.of(activeCustomer));
        when(passwordEncoder.matches("Pass@123", "$2a$10$encoded")).thenReturn(true);

        assertThrows(BadCredentialsException.class, () -> authService.login(new LoginRequest("sowmya@swiftdispatch.com", "Pass@123")));
    }

    @Test
    @DisplayName("Get current user succeeds and throws on missing user")
    void getCurrentUser_ValidAndMissing() {
        when(userRepository.findByEmail("sowmya@swiftdispatch.com")).thenReturn(Optional.of(activeCustomer));
        when(userRepository.findByEmail("missing@swiftdispatch.com")).thenReturn(Optional.empty());

        UserResponse res = authService.getCurrentUser("SOWMYA@swiftdispatch.com");
        assertEquals(10L, res.getId());
        assertEquals("Sowmya", res.getName());

        assertThrows(BadCredentialsException.class, () -> authService.getCurrentUser("missing@swiftdispatch.com"));
    }

    @Test
    @DisplayName("Get all users returns mapped list")
    void getAllUsers_ReturnsList() {
        when(userRepository.findAll()).thenReturn(List.of(activeCustomer));

        List<UserResponse> users = authService.getAllUsers();
        assertEquals(1, users.size());
        assertEquals("sowmya@swiftdispatch.com", users.get(0).getEmail());
    }

    @Test
    @DisplayName("BCrypt encodes and verifies passwords securely")
    void bcryptPasswordEncoding_Works() {
        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
        String hash = encoder.encode("Secret@123");

        assertNotEquals("Secret@123", hash);
        assertTrue(encoder.matches("Secret@123", hash));
        assertFalse(encoder.matches("Wrong@123", hash));
    }

    @Test
    @DisplayName("JwtService rejects expired and tampered tokens")
    void jwtService_RejectsExpiredAndTamperedTokens() {
        JwtService service = new JwtService();
        ReflectionTestUtils.setField(service, "secretKey", "TestOnlyJwtSecretKeyForUnitTestingPurposes123456789012345678901234567890");
        ReflectionTestUtils.setField(service, "expirationTime", -5000L);

        String expiredToken = service.generateToken(activeCustomer);
        assertTrue(service.isTokenExpired(expiredToken));
        assertFalse(service.isTokenValid(expiredToken, "sowmya@swiftdispatch.com"));

        ReflectionTestUtils.setField(service, "expirationTime", 3600000L);
        String validToken = service.generateToken(activeCustomer);
        String tampered = validToken.substring(0, validToken.length() - 4) + "AAAA";
        assertFalse(service.isTokenValid(tampered, "sowmya@swiftdispatch.com"));
        assertFalse(service.isTokenValid(validToken, "other@swiftdispatch.com"));
    }
}
