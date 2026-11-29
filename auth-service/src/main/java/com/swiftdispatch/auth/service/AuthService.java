package com.swiftdispatch.auth.service;

import java.util.List;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.swiftdispatch.auth.dto.LoginRequest;
import com.swiftdispatch.auth.dto.LoginResponse;
import com.swiftdispatch.auth.dto.RegisterRequest;
import com.swiftdispatch.auth.dto.UserResponse;
import com.swiftdispatch.auth.entity.Role;
import com.swiftdispatch.auth.entity.User;
import com.swiftdispatch.auth.repository.RoleRepository;
import com.swiftdispatch.auth.repository.UserRepository;
import com.swiftdispatch.auth.security.JwtService;

import jakarta.annotation.PostConstruct;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final JwtService jwtService;
    private final PasswordEncoder passwordEncoder;

    @Value("${seed.admin.password:}")
    private String adminSeedPassword;

    @Value("${seed.agent.password:}")
    private String agentSeedPassword;

    public AuthService(UserRepository userRepository,
                       RoleRepository roleRepository,
                       JwtService jwtService,
                       PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.jwtService = jwtService;
        this.passwordEncoder = passwordEncoder;
    }

    @PostConstruct
    public void seedInitialData() {
        // Ensure default roles exist
        for (String roleName : List.of("CUSTOMER", "DELIVERY_AGENT", "ADMIN")) {
            if (roleRepository.findByName(roleName).isEmpty()) {
                roleRepository.save(new Role(roleName));
            }
        }

        // Seed default admin user only if missing and seed password is configured
        if (adminSeedPassword != null && !adminSeedPassword.isBlank()
                && userRepository.findByEmail("admin@swiftdispatch.com").isEmpty()) {
            User admin = new User();
            admin.setName("System Admin");
            admin.setEmail("admin@swiftdispatch.com");
            admin.setPassword(passwordEncoder.encode(adminSeedPassword));
            admin.setPhone("+1234567890");
            admin.setRole("ADMIN");
            admin.setActive(true);
            userRepository.save(admin);
        }

        // Seed default delivery agent only if missing and seed password is configured
        if (agentSeedPassword != null && !agentSeedPassword.isBlank()
                && userRepository.findByEmail("agent@swiftdispatch.com").isEmpty()) {
            User agent = new User();
            agent.setName("Fast Courier Agent");
            agent.setEmail("agent@swiftdispatch.com");
            agent.setPassword(passwordEncoder.encode(agentSeedPassword));
            agent.setPhone("+1987654321");
            agent.setRole("DELIVERY_AGENT");
            agent.setActive(true);
            userRepository.save(agent);
        }
    }

    // REGISTER
    public UserResponse register(RegisterRequest request) {
        if (userRepository.findByEmail(request.getEmail().trim().toLowerCase()).isPresent()) {
            throw new IllegalStateException("Email already registered: " + request.getEmail());
        }

        String targetRole = (request.getRole() == null || request.getRole().isBlank())
                ? "CUSTOMER"
                : request.getRole().trim().toUpperCase();

        if ("ADMIN".equals(targetRole)) {
            throw new AccessDeniedException("Self-registration with ADMIN role is not permitted");
        }
        if (!List.of("CUSTOMER", "DELIVERY_AGENT").contains(targetRole)) {
            throw new IllegalArgumentException("Invalid role. Allowed roles: CUSTOMER, DELIVERY_AGENT");
        }

        User user = new User();
        user.setName(request.getName().trim());
        user.setEmail(request.getEmail().trim().toLowerCase());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setPhone(request.getPhone());
        user.setRole(targetRole);
        user.setActive(true);

        User savedUser = userRepository.save(user);
        return mapToUserResponse(savedUser);
    }

    // LOGIN
    public LoginResponse login(LoginRequest request) {
        User user = userRepository.findByEmail(request.getEmail().trim().toLowerCase())
                .orElseThrow(() -> new BadCredentialsException("Invalid email or password"));

        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new BadCredentialsException("Invalid email or password");
        }

        if (!user.isActive()) {
            throw new BadCredentialsException("User account is inactive");
        }

        String token = jwtService.generateToken(user);
        return new LoginResponse(token, user.getId(), user.getName(), user.getEmail(), user.getRole());
    }

    // GET CURRENT USER (/auth/me)
    public UserResponse getCurrentUser(String email) {
        User user = userRepository.findByEmail(email.trim().toLowerCase())
                .orElseThrow(() -> new BadCredentialsException("User not found with email: " + email));
        return mapToUserResponse(user);
    }

    // GET ALL USERS (ADMIN)
    public List<UserResponse> getAllUsers() {
        return userRepository.findAll().stream()
                .map(this::mapToUserResponse)
                .collect(Collectors.toList());
    }

    private UserResponse mapToUserResponse(User user) {
        return new UserResponse(
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getPhone(),
                user.getRole(),
                user.isActive(),
                user.getCreatedAt()
        );
    }
}
