package com.campuscourier.auth.service;

import com.campuscourier.user.model.User;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import javax.crypto.SecretKey;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * Creates and validates JWT access tokens (jjwt library, HS256).
 *
 * Token content (claims): subject = user UUID, plus email and role for
 * authorization decisions without a database hit per request.
 *
 * SECURITY RULES (for beginners — these matter more than the code):
 * - The signing secret comes from the JWT_SECRET environment variable,
 *   NEVER from source code. The application.properties default is an
 *   INSECURE placeholder for local development only.
 * - Tokens expire (default 1 hour). Short lifetime bounds the damage of
 *   a stolen token. There are NO refresh tokens in this MVP (see README
 *   for the recommended follow-up) — do not fake one with a long-lived
 *   access token.
 * - Passwords, tokens and keys are NEVER logged.
 */
@Service
public class JwtService {

    private static final Logger log = LoggerFactory.getLogger(JwtService.class);

    private final SecretKey signingKey;
    private final long expirationMs;

    public JwtService(
            @Value("${jwt.secret:dev-only-insecure-secret-change-me-please-use-at-least-32-bytes}")
            String secret,
            @Value("${jwt.expiration-ms:3600000}") long expirationMs) {
        byte[] keyBytes = secret.getBytes(StandardCharsets.UTF_8);
        if (keyBytes.length < 32) {
            throw new IllegalStateException(
                    "JWT secret must be at least 32 bytes (256 bits) for HS256. "
                            + "Set the JWT_SECRET environment variable.");
        }
        this.signingKey = Keys.hmacShaKeyFor(keyBytes);
        this.expirationMs = expirationMs;
        if (secret.startsWith("dev-only-insecure-secret")) {
            log.warn("Using INSECURE default JWT secret — set JWT_SECRET in production!");
        }
    }

    /** Signed token for a freshly authenticated user. */
    public String generateToken(User user) {
        Date now = new Date();
        return Jwts.builder()
                .subject(user.getId().toString())
                .claim("email", user.getEmail())
                .claim("role", user.getRole().name())
                .issuedAt(now)
                .expiration(new Date(now.getTime() + expirationMs))
                .signWith(signingKey)
                .compact();
    }

    /** True when signature is valid AND the token has not expired. */
    public boolean isValid(String token) {
        try {
            parseClaims(token);
            return true;
        } catch (JwtException | IllegalArgumentException ex) {
            return false;
        }
    }

    public String extractUserId(String token) {
        return parseClaims(token).getSubject();
    }

    public String extractEmail(String token) {
        return parseClaims(token).get("email", String.class);
    }

    public String extractRole(String token) {
        return parseClaims(token).get("role", String.class);
    }

    public long getExpirationSeconds() {
        return expirationMs / 1000;
    }

    private Claims parseClaims(String token) {
        return Jwts.parser()
                .verifyWith(signingKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}
