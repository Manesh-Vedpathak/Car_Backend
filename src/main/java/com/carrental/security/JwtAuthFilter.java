package com.carrental.security;

import com.carrental.repository.UserRepository;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

@Component
public class JwtAuthFilter extends OncePerRequestFilter {

    private final JwtService jwt;
    private final UserRepository users;

    public JwtAuthFilter(
            JwtService jwt,
            UserRepository users
    ) {
        this.jwt = jwt;
        this.users = users;
    }

    // =====================================
    // SKIP PUBLIC AUTH AND OPTIONS REQUESTS
    // =====================================

    @Override
    protected boolean shouldNotFilter(
            HttpServletRequest request
    ) {

        String path = request.getServletPath();

        return HttpMethod.OPTIONS.matches(request.getMethod())
                || path.startsWith("/api/auth/");
    }

    // =====================================
    // JWT AUTHENTICATION FILTER
    // =====================================

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain chain
    ) throws ServletException, IOException {

        String authorization =
                request.getHeader("Authorization");

        if (
            authorization != null &&
            authorization.startsWith("Bearer ") &&
            SecurityContextHolder.getContext()
                    .getAuthentication() == null
        ) {

            String token = authorization.substring(7);

            try {

                if (jwt.valid(token)) {

                    String email = jwt.username(token);

                    users.findByEmail(email).ifPresent(user -> {

                        var authorities = List.of(
                            new SimpleGrantedAuthority(
                                "ROLE_" + user.getRole().name()
                            )
                        );

                        var authentication =
                                new UsernamePasswordAuthenticationToken(
                                    user.getEmail(),
                                    null,
                                    authorities
                                );

                        SecurityContextHolder.getContext()
                                .setAuthentication(authentication);

                    });

                }

            } catch (Exception exception) {

                SecurityContextHolder.clearContext();

            }
        }

        chain.doFilter(request, response);
    }
}