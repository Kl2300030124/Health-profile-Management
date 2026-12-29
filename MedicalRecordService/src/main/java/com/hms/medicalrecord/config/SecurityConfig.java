package com.hms.medicalrecord.config;

import com.hms.medicalrecord.security.JwtAuthenticationFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.client.RestClient;

@Configuration
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, JwtAuthenticationFilter jwtFilter) throws Exception {
        return http
                .csrf(csrf -> csrf.disable())
                .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/api/health").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/medical-records/**", "/api/prescriptions/**").hasAnyRole("DOCTOR", "ADMIN", "INTERNAL")
                        .requestMatchers(HttpMethod.PUT, "/api/medical-records/**", "/api/prescriptions/**").hasAnyRole("DOCTOR", "ADMIN", "INTERNAL")
                        .requestMatchers(HttpMethod.PATCH, "/api/medical-records/**", "/api/prescriptions/**").hasAnyRole("DOCTOR", "ADMIN", "INTERNAL")
                        .anyRequest().authenticated())
                .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class)
                .build();
    }

    @Bean
    public RestClient restClient() {
        return RestClient.create();
    }
}
