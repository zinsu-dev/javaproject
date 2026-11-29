package com.campuscourier.auth.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.campuscourier.auth.dto.AuthResponse;
import com.campuscourier.auth.dto.LoginRequest;
import com.campuscourier.auth.dto.RegisterRequest;
import com.campuscourier.common.exception.ConflictException;
import com.campuscourier.user.model.User;
import com.campuscourier.user.model.UserRole;
import com.campuscourier.user.repository.UserRepository;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * AuthService tests WITHOUT Spring or a database. The repository,
 * encoder, authentication manager and JWT service are faked.
 */
@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private JwtService jwtService;

    private AuthService authService;

    @BeforeEach
    void setUp() {
        authService = new AuthService(userRepository, passwordEncoder,
                authenticationManager, jwtService);
    }

    private static RegisterRequest registerRequest() {
        RegisterRequest request = new RegisterRequest();
        request.setFullName("New Customer");
        request.setEmail("New@Example.com");
        request.setPassword("password123");
        return request;
    }

    @Test
    void registerCreatesCustomerWithHashedPassword() {
        when(userRepository.existsByEmail("new@example.com")).thenReturn(false);
        when(passwordEncoder.encode("password123")).thenReturn("bcrypt-hash");
        when(userRepository.save(any(User.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(jwtService.generateToken(any())).thenReturn("test-token");
        when(jwtService.getExpirationSeconds()).thenReturn(3600L);

        AuthResponse response = authService.register(registerRequest());

        // Email normalized, role forced to CUSTOMER, password hashed.
        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(saved.capture());
        assertEquals("new@example.com", saved.getValue().getEmail());
        assertEquals(UserRole.CUSTOMER, saved.getValue().getRole());
        assertEquals("bcrypt-hash", saved.getValue().getPasswordHash());
        // Response carries the token, never any password material.
        assertEquals("test-token", response.getAccessToken());
        assertEquals("Bearer", response.getTokenType());
        assertEquals(3600L, response.getExpiresIn());
        assertEquals("new@example.com", response.getUser().getEmail());
        assertEquals(UserRole.CUSTOMER, response.getUser().getRole());
    }

    @Test
    void registerRejectsDuplicateEmail() {
        when(userRepository.existsByEmail("new@example.com")).thenReturn(true);

        assertThrows(ConflictException.class, () -> authService.register(registerRequest()));
        verify(userRepository, never()).save(any());
        verify(passwordEncoder, never()).encode(any());
    }

    @Test
    void passwordEncoderIsAlwaysUsed() {
        // Guard against a future "simplification" that stores plaintext:
        // registration must call the encoder exactly once.
        when(userRepository.existsByEmail(any())).thenReturn(false);
        when(passwordEncoder.encode(any())).thenReturn("bcrypt-hash");
        when(userRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        authService.register(registerRequest());

        verify(passwordEncoder).encode("password123");
    }

    @Test
    void loginReturnsTokenForValidCredentials() {
        LoginRequest request = new LoginRequest();
        request.setEmail("user@example.com");
        request.setPassword("password123");
        User user = new User("User", "user@example.com", "bcrypt-hash", UserRole.RIDER);
        Authentication authentication =
                new UsernamePasswordAuthenticationToken("user@example.com", null);
        when(authenticationManager.authenticate(any())).thenReturn(authentication);
        when(userRepository.findByEmail("user@example.com")).thenReturn(Optional.of(user));
        when(jwtService.generateToken(user)).thenReturn("login-token");
        when(jwtService.getExpirationSeconds()).thenReturn(3600L);

        AuthResponse response = authService.login(request);

        assertEquals("login-token", response.getAccessToken());
        assertEquals(UserRole.RIDER, response.getUser().getRole());
        verify(authenticationManager).authenticate(any(UsernamePasswordAuthenticationToken.class));
    }

    @Test
    void loginFailurePropagatesAsBadCredentials() {
        LoginRequest request = new LoginRequest();
        request.setEmail("user@example.com");
        request.setPassword("wrong");
        when(authenticationManager.authenticate(any()))
                .thenThrow(new BadCredentialsException("Bad credentials"));

        // GlobalExceptionHandler maps this to 401 with a generic message.
        assertThrows(BadCredentialsException.class, () -> authService.login(request));
        verify(userRepository, never()).findByEmail(any());
    }

    @Test
    void currentUserResolvesFromSecurityContext() {
        User user = new User("User", "user@example.com", "hash", UserRole.ADMIN);
        org.springframework.security.core.context.SecurityContextHolder.getContext()
                .setAuthentication(new UsernamePasswordAuthenticationToken(
                        "user@example.com", null,
                        java.util.List.of(new org.springframework.security.core.authority
                                .SimpleGrantedAuthority("ROLE_ADMIN"))));
        when(userRepository.findByEmail("user@example.com")).thenReturn(Optional.of(user));

        try {
            assertEquals(user, authService.getCurrentUser());
        } finally {
            org.springframework.security.core.context.SecurityContextHolder.clearContext();
        }
    }

    @Test
    void currentUserIsNullWhenUnauthenticated() {
        org.springframework.security.core.context.SecurityContextHolder.clearContext();

        assertEquals(null, authService.getCurrentUser());
    }

    @Test
    void isAdminReflectsRole() {
        User admin = new User("A", "a@x.com", "h", UserRole.ADMIN);
        User customer = new User("C", "c@x.com", "h", UserRole.CUSTOMER);

        assertTrue(authService.isAdmin(admin));
        assertEquals(false, authService.isAdmin(customer));
        assertEquals(false, authService.isAdmin(null));
    }

    @Test
    void requireUserThrowsWhenUnauthenticated() {
        org.springframework.security.core.context.SecurityContextHolder.clearContext();

        assertThrows(org.springframework.security.core.AuthenticationException.class,
                () -> authService.requireUser());
    }
}
