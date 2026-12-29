package com.hms.doctor.config;

import com.hms.doctor.security.JwtAuthenticationFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, JwtAuthenticationFilter jwtFilter) throws Exception {
        return http
                .csrf(csrf -> csrf.disable())
                .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/api/health").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/departments/**", "/api/doctors/**", "/api/availability/**").permitAll()
                        .requestMatchers("/api/availability/*/book", "/api/availability/*/release").hasAnyRole("INTERNAL", "ADMIN", "DOCTOR", "PATIENT")
                        .requestMatchers("/api/departments/**").hasAnyRole("ADMIN", "INTERNAL")
                        .requestMatchers(HttpMethod.POST, "/api/doctors").hasAnyRole("ADMIN", "INTERNAL")
                        .requestMatchers(HttpMethod.DELETE, "/api/doctors/**").hasAnyRole("ADMIN", "INTERNAL")
                        .requestMatchers("/api/doctors/**", "/api/availability/**").hasAnyRole("ADMIN", "DOCTOR", "INTERNAL")
                        .anyRequest().authenticated())
                .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class)
                .build();
    }
}
