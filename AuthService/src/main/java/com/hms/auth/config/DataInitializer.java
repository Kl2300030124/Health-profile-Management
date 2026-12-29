package com.hms.auth.config;

import com.hms.auth.model.Role;
import com.hms.auth.model.User;
import com.hms.auth.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class DataInitializer {

    @Bean
    CommandLineRunner seedDefaultUsers(UserRepository userRepository,
                                       PasswordEncoder passwordEncoder,
                                       @Value("${app.seed.enabled:true}") boolean seedEnabled) {
        return args -> {
            if (!seedEnabled) return;
            seedIfMissing(userRepository, passwordEncoder, "System Admin", "admin@hms.local", "Admin@123", "+91-9000000001", Role.ADMIN);
            seedIfMissing(userRepository, passwordEncoder, "Dr. Ananya Rao", "ananya.rao@hms.local", "Doctor@123", "+91-9000000011", Role.DOCTOR);
            seedIfMissing(userRepository, passwordEncoder, "Dr. Vikram Mehta", "vikram.mehta@hms.local", "Doctor@123", "+91-9000000012", Role.DOCTOR);
        };
    }

    private void seedIfMissing(UserRepository repo, PasswordEncoder encoder,
                               String name, String email, String password, String phone, Role role) {
        if (!repo.existsByEmailIgnoreCase(email)) {
            User user = new User();
            user.setFullName(name);
            user.setEmail(email);
            user.setPasswordHash(encoder.encode(password));
            user.setPhone(phone);
            user.setRole(role);
            user.setActive(true);
            repo.save(user);
        }
    }
}
