package com.campuscourier.auth.service;

import com.campuscourier.auth.dto.AuthResponse;
import com.campuscourier.auth.dto.LoginRequest;
import com.campuscourier.auth.dto.RegisterRequest;
import com.campuscourier.common.exception.ConflictException;
import com.campuscourier.user.dto.UserResponse;
import com.campuscourier.user.model.User;
import com.campuscourier.user.model.UserRole;
import com.campuscourier.user.repository.UserRepository;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Authentication use-cases: register, login, and "who am I".
 *
 * ROLE RULE (the important one): register() hard-codes CUSTOMER.
 * There is no role input anywhere in this flow, so self-promotion via
 * a crafted request body is structurally impossible. ADMIN and RIDER
 * accounts are created only through the admin process (AdminService /
 * local bootstrap).
 */
@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    public AuthService(UserRepository userRepository,
                       PasswordEncoder passwordEncoder,
                       AuthenticationManager authenticationManager,
                       JwtService jwtService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
    }

    /** Public sign-up. ALWAYS creates a CUSTOMER, hashes the password. */
    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String email = request.getEmail().trim().toLowerCase();
        if (userRepository.existsByEmail(email)) {
            throw new ConflictException("An account with this email already exists.");
        }
        User user = new User(
                request.getFullName().trim(),
                email,
                passwordEncoder.encode(request.getPassword()),
                UserRole.CUSTOMER);
        User saved = userRepository.save(user);
        return tokenFor(saved);
    }

    /**
     * Verifies credentials and returns a token. Wrong email or password
     * both surface as BadCredentialsException (mapped to 401) — the
     * response never reveals which half was wrong.
     */
    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        request.getEmail().trim().toLowerCase(), request.getPassword()));
        User user = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new IllegalStateException("Authenticated user not found."));
        return tokenFor(user);
    }

    /** The currently logged-in user, or null when unauthenticated. */
    @Transactional(readOnly = true)
    public User getCurrentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        // AnonymousAuthenticationToken (Spring's "nobody") reports
        // isAuthenticated() == true, so it needs its own check.
        if (authentication == null || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {
            return null;
        }
        return userRepository.findByEmail(authentication.getName()).orElse(null);
    }

    /** Same, but throws when nobody is logged in (secured endpoints). */
    @Transactional(readOnly = true)
    public User requireUser() {
        User user = getCurrentUser();
        if (user == null) {
            throw new org.springframework.security.authentication
                    .AuthenticationCredentialsNotFoundException("Authentication required.");
        }
        return user;
    }

    public boolean isAdmin(User user) {
        return user != null && user.getRole() == UserRole.ADMIN;
    }

    private AuthResponse tokenFor(User user) {
        return AuthResponse.of(
                jwtService.generateToken(user),
                jwtService.getExpirationSeconds(),
                UserResponse.from(user));
    }
}
