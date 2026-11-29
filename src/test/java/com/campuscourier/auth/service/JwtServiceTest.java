package com.campuscourier.auth.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.campuscourier.user.model.User;
import com.campuscourier.user.model.UserRole;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * JWT behaviour WITHOUT Spring: the service is constructed directly
 * with an explicit test secret (the @Value annotations are only used
 * by Spring; direct construction bypasses them).
 */
class JwtServiceTest {

    private static final String SECRET =
            "test-only-secret-that-is-long-enough-for-hs256-minimums";

    private JwtService jwtService;
    private User user;

    @BeforeEach
    void setUp() {
        jwtService = new JwtService(SECRET, 3_600_000);
        // A persisted user always has an id; unit tests fake one.
        user = mock(User.class);
        when(user.getId()).thenReturn(UUID.randomUUID());
        when(user.getEmail()).thenReturn("user@test.local");
        when(user.getRole()).thenReturn(UserRole.CUSTOMER);
    }

    @Test
    void generatedTokenValidatesAndCarriesClaims() {
        String token = jwtService.generateToken(user);

        assertTrue(jwtService.isValid(token));
        assertEquals(user.getId().toString(), jwtService.extractUserId(token));
        assertEquals("user@test.local", jwtService.extractEmail(token));
        assertEquals("CUSTOMER", jwtService.extractRole(token));
    }

    @Test
    void tamperedTokenIsRejected() {
        String token = jwtService.generateToken(user);

        assertFalse(jwtService.isValid(token + "tampered"));
    }

    @Test
    void garbageTokenIsRejected() {
        assertFalse(jwtService.isValid("not-a-token"));
        assertFalse(jwtService.isValid(""));
        assertFalse(jwtService.isValid(null));
    }

    @Test
    void expiredTokenIsRejected() {
        JwtService instantExpiry = new JwtService(SECRET, -1000);

        assertFalse(instantExpiry.isValid(instantExpiry.generateToken(user)));
    }

    @Test
    void shortSecretIsRefused() {
        assertThrows(IllegalStateException.class,
                () -> new JwtService("too-short", 3_600_000));
    }

    @Test
    void extractionFromInvalidTokenThrows() {
        assertThrows(Exception.class, () -> jwtService.extractUserId("bogus"));
    }

    @Test
    void expiryIsExposedInSeconds() {
        assertEquals(3600, jwtService.getExpirationSeconds());
    }

    @Test
    void roleClaimReflectsUserRole() {
        User admin = mock(User.class);
        when(admin.getId()).thenReturn(UUID.randomUUID());
        when(admin.getEmail()).thenReturn("admin@test.local");
        when(admin.getRole()).thenReturn(UserRole.ADMIN);

        assertEquals("ADMIN", jwtService.extractRole(jwtService.generateToken(admin)));
    }

    @Test
    void userIdClaimMatchesEntity() {
        String token = jwtService.generateToken(user);

        assertEquals(user.getId(), UUID.fromString(jwtService.extractUserId(token)));
    }
}
