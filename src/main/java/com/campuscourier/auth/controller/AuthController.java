package com.campuscourier.auth.controller;

import com.campuscourier.auth.dto.AuthResponse;
import com.campuscourier.auth.dto.LoginRequest;
import com.campuscourier.auth.dto.RegisterRequest;
import com.campuscourier.auth.service.AuthService;
import com.campuscourier.user.dto.UserResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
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
@Tag(name = "Auth", description = "Registration, login and the current-user profile. Register/login are public; /me needs a token.")
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    /** Public sign-up. ALWAYS creates a CUSTOMER (see AuthService). */
    @SecurityRequirements()
    @Operation(summary = "Register a customer",
            description = "Public. ALWAYS creates a CUSTOMER — there is no role field to tamper with. 201 + token, 400 on invalid input, 409 on duplicate email.")
    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.register(request));
    }

    /** Public login. Wrong credentials → 401 with a generic message. */
    @SecurityRequirements()
    @Operation(summary = "Log in",
            description = "Public. Verifies credentials and returns a Bearer token. Wrong email or password both yield 401 with the same generic message.")
    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(authService.login(request));
    }

    /** The caller's own safe profile (never any password material). */
    @Operation(summary = "My profile",
            description = "The caller's safe profile (never any password material). 401 without a valid token.")
    @GetMapping("/me")
    public ResponseEntity<UserResponse> me() {
        return ResponseEntity.ok(UserResponse.from(authService.requireUser()));
    }
}
