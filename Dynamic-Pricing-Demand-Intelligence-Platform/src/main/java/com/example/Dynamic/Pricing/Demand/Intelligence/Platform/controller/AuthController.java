
package com.example.Dynamic.Pricing.Demand.Intelligence.Platform.controller;

import com.example.Dynamic.Pricing.Demand.Intelligence.Platform.dto.AuthResponse;
import com.example.Dynamic.Pricing.Demand.Intelligence.Platform.dto.LoginRequest;
import com.example.Dynamic.Pricing.Demand.Intelligence.Platform.dto.RegisterRequest;
import com.example.Dynamic.Pricing.Demand.Intelligence.Platform.service.AuthService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    public ResponseEntity<Map<String, String>> register(
            @Valid @RequestBody RegisterRequest request) {

        try {
            String message = authService.register(request);

            return ResponseEntity
                    .status(HttpStatus.CREATED)
                    .body(Map.of("message", message));

        } catch (IllegalArgumentException ex) {
            return ResponseEntity
                    .status(HttpStatus.CONFLICT)
                    .body(Map.of("message", ex.getMessage()));
        }
    }

    @PostMapping("/login")
    public ResponseEntity<Map<String, Object>> login(
            @Valid @RequestBody LoginRequest request) {

        try {
            AuthResponse result = authService.login(request);

            return ResponseEntity.ok(Map.of(
                    "token", result.getToken(),
                    "tokenType", result.getTokenType(),
                    "email", result.getEmail(),
                    "role", result.getRole()
            ));

        } catch (BadCredentialsException ex) {
            return ResponseEntity
                    .status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of(
                            "message", "Invalid email or password"
                    ));

        } catch (AuthenticationException ex) {
            return ResponseEntity
                    .status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of(
                            "message",
                            "Login failed. Check your account status and credentials."
                    ));
        }
    }
}
