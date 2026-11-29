package com.campuscourier.auth.controller;

import com.campuscourier.auth.dto.AuthResponse;
import com.campuscourier.auth.dto.LoginRequest;
import com.campuscourier.auth.dto.RegisterRequest;
import com.campuscourier.auth.service.AuthService;
import com.campuscourier.user.dto.UserResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Authentication API. Register and login are PUBLIC (SecurityConfig);
 * /me needs a valid Bearer token.
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    /** Public sign-up. ALWAYS creates a CUSTOMER (see AuthService). */
    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.register(request));
    }

    /** Public login. Wrong credentials → 401 with a generic message. */
    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(authService.login(request));
    }

    /** The caller's own safe profile (never any password material). */
    @GetMapping("/me")
    public ResponseEntity<UserResponse> me() {
        return ResponseEntity.ok(UserResponse.from(authService.requireUser()));
    }
}
