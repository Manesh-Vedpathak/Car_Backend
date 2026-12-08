package com.carrental.config;

import com.carrental.security.JwtAuthFilter;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

@Configuration
public class SecurityConfig {

    // PASSWORD ENCODER
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    // SECURITY FILTER CHAIN
    @Bean
    public SecurityFilterChain filterChain(
            HttpSecurity http,
            JwtAuthFilter jwt,
            @Value("${app.cors.allowed-origin}") String origin
    ) throws Exception {

        http
            // Disable CSRF for stateless JWT authentication
            .csrf(csrf -> csrf.disable())

            // CORS CONFIGURATION
            .cors(cors -> cors.configurationSource(request -> {

                CorsConfiguration config = new CorsConfiguration();

                config.setAllowedOrigins(List.of(origin));

                config.setAllowedMethods(List.of(
                    "GET",
                    "POST",
                    "PUT",
                    "PATCH",
                    "DELETE",
                    "OPTIONS"
                ));

                config.setAllowedHeaders(List.of("*"));

                config.setAllowCredentials(true);

                UrlBasedCorsConfigurationSource source =
                        new UrlBasedCorsConfigurationSource();

                source.registerCorsConfiguration("/**", config);

                return config;
            }))

            // JWT STATELESS SESSION
            .sessionManagement(session ->
                session.sessionCreationPolicy(
                    SessionCreationPolicy.STATELESS
                )
            )

            // AUTHORIZATION RULES
            .authorizeHttpRequests(auth -> auth

                // PUBLIC AUTHENTICATION ENDPOINTS
                .requestMatchers(
                    "/api/auth/**"
                ).permitAll()

                // PUBLIC CAR ENDPOINTS
                .requestMatchers(
                    "/api/cars/**"
                ).permitAll()

                // PUBLIC CAR IMAGES
                .requestMatchers(
                    "/uploads/cars/**"
                ).permitAll()

                // PUBLIC CUSTOMER PROFILE IMAGES
                .requestMatchers(
                    "/uploads/profiles/**"
                ).permitAll()

                // ERROR ENDPOINT
                .requestMatchers(
                    "/error"
                ).permitAll()

                // ADMIN ENDPOINTS
                .requestMatchers(
                    "/api/admin/**"
                ).hasRole("ADMIN")

                // ALL OTHER ENDPOINTS REQUIRE AUTHENTICATION
                .anyRequest().authenticated()
            )

            // JWT AUTHENTICATION FILTER
            .addFilterBefore(
                jwt,
                UsernamePasswordAuthenticationFilter.class
            );

        return http.build();
    }
}