package com.carrental.controller;

import com.carrental.dto.*;
import com.carrental.model.*;
import com.carrental.repository.UserRepository;
import com.carrental.security.JwtService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.Locale;
import java.util.Map;
import java.util.Objects;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final JwtService jwt;

    public AuthController(
            UserRepository users,
            PasswordEncoder encoder,
            JwtService jwt
    ) {
        this.users = users;
        this.encoder = encoder;
        this.jwt = jwt;
    }

    // =====================================
    // REGISTER
    // =====================================

    @PostMapping("/register")
    public ResponseEntity<?> register(
            @Valid @RequestBody RegisterRequest r
    ) {

        String email = r.email()
                .trim()
                .toLowerCase(Locale.ROOT);

        if (users.existsByEmail(email)) {
            return ResponseEntity.badRequest()
                    .body(Map.of(
                            "message",
                            "Email already registered."
                    ));
        }

        User u = new User();

        u.setName(r.name());
        u.setEmail(email);
        u.setPassword(encoder.encode(r.password()));
        u.setMobile(r.mobile());
        u.setRole(Role.CUSTOMER);

        users.save(u);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Map.of(
                        "message",
                        "Registration successful."
                ));
    }

    // =====================================
    // LOGIN
    // =====================================

    @PostMapping("/login")
    public ResponseEntity<?> login(
            @Valid @RequestBody AuthRequest r
    ) {

        String email = r.email()
                .trim()
                .toLowerCase(Locale.ROOT);

        User u = users.findByEmail(email).orElse(null);

        if (u == null ||
                !encoder.matches(r.password(), u.getPassword())) {

            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of(
                            "message",
                            "Invalid email or password."
                    ));
        }

        return ResponseEntity.ok(Map.of(
                "success", true,
                "token", jwt.generate(
                        u.getEmail(),
                        u.getRole().name()
                ),
                "userId", u.getId(),
                "name", u.getName(),
                "email", u.getEmail(),
                "role", u.getRole().name()
        ));
    }

    // =====================================
    // FORGOT PASSWORD - VERIFY EMAIL
    // =====================================

    @PostMapping("/forgot-password")
    public ResponseEntity<?> forgotPassword(
            @RequestBody Map<String, String> request
    ) {

        String email = request.get("email");

        if (email == null || email.isBlank()) {
            return ResponseEntity.badRequest()
                    .body(Map.of(
                            "message",
                            "Please enter your registered email."
                    ));
        }

        email = email.trim().toLowerCase(Locale.ROOT);

        User user = users.findByEmail(email).orElse(null);

        if (user == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of(
                            "message",
                            "No account found with this email address."
                    ));
        }

        return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "Email verified successfully."
        ));
    }

    // =====================================
    // RESET PASSWORD
    // =====================================

    @PostMapping("/reset-password")
    public ResponseEntity<?> resetPassword(
            @RequestBody Map<String, String> request
    ) {

        String email = request.get("email");
        String newPassword = request.get("newPassword");
        String confirmPassword = request.get("confirmPassword");

        if (email == null || email.isBlank()) {
            return ResponseEntity.badRequest()
                    .body(Map.of(
                            "message",
                            "Email is required."
                    ));
        }

        if (newPassword == null || newPassword.length() < 8) {
            return ResponseEntity.badRequest()
                    .body(Map.of(
                            "message",
                            "Password must contain at least 8 characters."
                    ));
        }

        if (confirmPassword == null ||
                !newPassword.equals(confirmPassword)) {

            return ResponseEntity.badRequest()
                    .body(Map.of(
                            "message",
                            "New password and confirm password do not match."
                    ));
        }

        String normalizedEmail = email
                .trim()
                .toLowerCase(Locale.ROOT);

        User user = users.findByEmail(normalizedEmail)
                .orElse(null);

        if (user == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of(
                            "message",
                            "Account not found. Please verify your email again."
                    ));
        }

        user.setPassword(encoder.encode(newPassword));

        users.save(user);

        return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "Password reset successfully. Please sign in."
        ));
    }

    // =====================================
    // CURRENT USER
    // =====================================

    @GetMapping("/me")
    public Map<String, Object> me(
            com.carrental.service.CurrentUserService current
    ) {

        User u = current.get();

        return Map.of(
                "id", u.getId(),
                "name", u.getName(),
                "email", u.getEmail(),
                "role", u.getRole().name(),
                "mobile", Objects.toString(u.getMobile(), "")
        );
    }
}