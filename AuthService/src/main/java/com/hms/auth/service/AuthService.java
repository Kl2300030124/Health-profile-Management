package com.hms.auth.service;

import com.hms.auth.client.DownstreamClient;
import com.hms.auth.dto.*;
import com.hms.auth.exception.ApiException;
import com.hms.auth.model.Role;
import com.hms.auth.model.User;
import com.hms.auth.repository.UserRepository;
import com.hms.auth.security.JwtService;
import io.jsonwebtoken.Claims;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final DownstreamClient downstreamClient;

    public AuthService(UserRepository userRepository,
                       PasswordEncoder passwordEncoder,
                       JwtService jwtService,
                       DownstreamClient downstreamClient) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.downstreamClient = downstreamClient;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        Map<String, String> errors = new LinkedHashMap<>();
        if (isBlank(request.getFullName())) {
            errors.put("fullName", "Full name is required");
        }
        if (isBlank(request.getEmail()) || !request.getEmail().contains("@")) {
            errors.put("email", "A valid email address is required");
        }
        if (isBlank(request.getPassword()) || request.getPassword().length() < 6) {
            errors.put("password", "Password must be at least 6 characters");
        }
        if (!errors.isEmpty()) {
            throw new ApiException(400, "Validation failed", errors);
        }

        String normalizedEmail = request.getEmail().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new ApiException(409, "An account with this email already exists");
        }

        Role role = parseRole(request.getRole());

        User user = new User();
        user.setFullName(request.getFullName().trim());
        user.setEmail(normalizedEmail);
        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        user.setPhone(request.getPhone());
        user.setRole(role);
        user.setActive(true);
        User saved = userRepository.save(user);

        Long patientId = null;
        if (role == Role.PATIENT) {
            String[] names = splitName(saved.getFullName());
            Map<String, Object> patientPayload = new HashMap<>();
            patientPayload.put("userId", saved.getId());
            patientPayload.put("firstName", names[0]);
            patientPayload.put("lastName", names[1]);
            patientPayload.put("email", saved.getEmail());
            patientPayload.put("phone", saved.getPhone());
            patientPayload.put("dateOfBirth", request.getDateOfBirth() != null ? request.getDateOfBirth().toString() : null);
            patientPayload.put("gender", request.getGender());
            patientPayload.put("bloodGroup", request.getBloodGroup());
            patientPayload.put("address", request.getAddress());
            patientPayload.put("emergencyContactName", request.getEmergencyContactName());
            patientPayload.put("emergencyContactPhone", request.getEmergencyContactPhone());
            patientPayload.put("allergies", request.getAllergies());
            patientId = downstreamClient.createPatientProfile(patientPayload);
        }

        downstreamClient.sendWelcomeNotification(
                saved.getId(), patientId, saved.getEmail(), saved.getPhone(), saved.getRole().name(), saved.getFullName());

        String token = jwtService.generateToken(saved);
        return new AuthResponse(token, saved.getId(), patientId, saved.getFullName(),
                saved.getEmail(), saved.getPhone(), saved.getRole().name(), jwtService.getExpirationMs());
    }

    public AuthResponse login(LoginRequest request) {
        if (isBlank(request.getEmail()) || isBlank(request.getPassword())) {
            throw new ApiException(400, "Email and password are required");
        }
        User user = userRepository.findByEmailIgnoreCase(request.getEmail().trim())
                .orElseThrow(() -> new ApiException(401, "Invalid email or password"));

        if (!user.isActive()) {
            throw new ApiException(403, "User account is deactivated");
        }
        if (!passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            throw new ApiException(401, "Invalid email or password");
        }

        Long patientId = null;
        if (user.getRole() == Role.PATIENT) {
            patientId = downstreamClient.lookupPatientIdByUserId(user.getId());
        }

        String token = jwtService.generateToken(user);
        return new AuthResponse(token, user.getId(), patientId, user.getFullName(),
                user.getEmail(), user.getPhone(), user.getRole().name(), jwtService.getExpirationMs());
    }

    public TokenValidationResponse validateToken(String token) {
        if (isBlank(token) || !jwtService.isValid(token)) {
            return new TokenValidationResponse(false, null, null, null, null);
        }
        Claims claims = jwtService.parseClaims(token);
        Long userId = claims.get("userId", Number.class) != null
                ? claims.get("userId", Number.class).longValue() : null;
        return new TokenValidationResponse(
                true, userId, claims.getSubject(),
                claims.get("fullName", String.class),
                claims.get("role", String.class));
    }

    public UserResponse getUserById(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ApiException(404, "User not found with id: " + id));
        return toResponse(user);
    }

    public List<UserResponse> getAllUsers(String roleFilter) {
        List<User> users = isBlank(roleFilter)
                ? userRepository.findAll()
                : userRepository.findByRole(parseRole(roleFilter));
        return users.stream().map(this::toResponse).toList();
    }

    @Transactional
    public UserResponse updateUserStatus(Long id, boolean active) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ApiException(404, "User not found with id: " + id));
        user.setActive(active);
        return toResponse(userRepository.save(user));
    }

    private UserResponse toResponse(User u) {
        return new UserResponse(u.getId(), u.getFullName(), u.getEmail(), u.getPhone(),
                u.getRole().name(), u.isActive(), u.getCreatedAt());
    }

    private Role parseRole(String roleStr) {
        if (isBlank(roleStr)) {
            return Role.PATIENT;
        }
        try {
            return Role.valueOf(roleStr.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new ApiException(400, "Invalid role: " + roleStr + ". Allowed: PATIENT, DOCTOR, ADMIN");
        }
    }

    private String[] splitName(String fullName) {
        String trimmed = fullName.trim();
        int idx = trimmed.indexOf(' ');
        if (idx < 0) {
            return new String[]{trimmed, "Patient"};
        }
        return new String[]{trimmed.substring(0, idx).trim(), trimmed.substring(idx + 1).trim()};
    }

    private boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }
}
