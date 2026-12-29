package com.hms.auth;

import com.hms.auth.client.DownstreamClient;
import com.hms.auth.dto.AuthResponse;
import com.hms.auth.dto.LoginRequest;
import com.hms.auth.dto.RegisterRequest;
import com.hms.auth.exception.ApiException;
import com.hms.auth.model.Role;
import com.hms.auth.model.User;
import com.hms.auth.repository.UserRepository;
import com.hms.auth.security.JwtService;
import com.hms.auth.service.AuthService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class AuthServiceTest {

    private UserRepository userRepository;
    private PasswordEncoder passwordEncoder;
    private JwtService jwtService;
    private DownstreamClient downstreamClient;
    private AuthService authService;

    @BeforeEach
    void setUp() {
        userRepository = Mockito.mock(UserRepository.class);
        passwordEncoder = new BCryptPasswordEncoder();
        jwtService = new JwtService("SE1TLVNwcmluZ0Jvb3QtTWljcm9zZXJ2aWNlcy1KV1QtU2VjcmV0LUtleS0yMDI2LUhvc3BpdGFsLU1hbmFnZW1lbnQtU3lzdGVt", 3600000L);
        downstreamClient = Mockito.mock(DownstreamClient.class);
        authService = new AuthService(userRepository, passwordEncoder, jwtService, downstreamClient);
    }

    @Test
    void registerPatientCreatesProfileAndReturnsJwt() {
        RegisterRequest req = new RegisterRequest();
        req.setFullName("Rohan Verma");
        req.setEmail("rohan@example.com");
        req.setPassword("Pass@123");
        req.setPhone("+91-9876543210");

        when(userRepository.existsByEmailIgnoreCase("rohan@example.com")).thenReturn(false);
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(101L);
            return u;
        });
        when(downstreamClient.createPatientProfile(any())).thenReturn(501L);

        AuthResponse res = authService.register(req);

        assertEquals(101L, res.getUserId());
        assertEquals(501L, res.getPatientId());
        assertEquals("PATIENT", res.getRole());
        assertTrue(jwtService.isValid(res.getToken()));
        verify(downstreamClient).sendWelcomeNotification(101L, 501L, "rohan@example.com", "+91-9876543210", "PATIENT", "Rohan Verma");
    }

    @Test
    void loginRejectsWrongPassword() {
        User u = new User();
        u.setId(1L);
        u.setFullName("Rohan Verma");
        u.setEmail("rohan@example.com");
        u.setPasswordHash(passwordEncoder.encode("CorrectPass"));
        u.setRole(Role.PATIENT);
        u.setActive(true);
        when(userRepository.findByEmailIgnoreCase("rohan@example.com")).thenReturn(Optional.of(u));

        LoginRequest req = new LoginRequest();
        req.setEmail("rohan@example.com");
        req.setPassword("WrongPass");

        ApiException ex = assertThrows(ApiException.class, () -> authService.login(req));
        assertEquals(401, ex.getStatus());
    }
}
