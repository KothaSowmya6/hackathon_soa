package com.swiftdispatch.auth;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.annotation.Transactional;

import com.swiftdispatch.auth.entity.Role;
import com.swiftdispatch.auth.entity.User;
import com.swiftdispatch.auth.repository.RoleRepository;
import com.swiftdispatch.auth.repository.UserRepository;

@SpringBootTest
@Transactional
class AuthRepositoryTests {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Test
    @DisplayName("Save and find User by email")
    void saveAndFindUser() {
        User user = new User();
        user.setName("DB Tester");
        user.setEmail("db_tester@swiftdispatch.com");
        user.setPassword("hashed");
        user.setRole("CUSTOMER");
        user.setActive(true);

        User saved = userRepository.saveAndFlush(user);
        assertNotNull(saved.getId());
        assertNotNull(saved.getCreatedAt());
        assertTrue(userRepository.findByEmail("db_tester@swiftdispatch.com").isPresent());
    }

    @Test
    @DisplayName("Unique email constraint rejects duplicate user")
    void duplicateEmailConstraint_ThrowsException() {
        User u1 = new User();
        u1.setName("U1");
        u1.setEmail("dup_db@swiftdispatch.com");
        u1.setPassword("p1");
        u1.setRole("CUSTOMER");
        userRepository.saveAndFlush(u1);

        User u2 = new User();
        u2.setName("U2");
        u2.setEmail("dup_db@swiftdispatch.com");
        u2.setPassword("p2");
        u2.setRole("CUSTOMER");

        assertThrows(DataIntegrityViolationException.class, () -> userRepository.saveAndFlush(u2));
    }

    @Test
    @DisplayName("Save and find Role by name")
    void saveAndFindRole() {
        Role role = new Role("DISPATCHER");
        Role saved = roleRepository.saveAndFlush(role);
        assertNotNull(saved.getId());
        assertTrue(roleRepository.findByName("DISPATCHER").isPresent());
    }
}
