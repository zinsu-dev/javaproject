package com.campuscourier.auth.dto;

import com.campuscourier.user.dto.UserResponse;

/**
 * Returned by register and login: the token plus who it belongs to.
 * expiresIn is seconds until the token stops working.
 */
public class AuthResponse {

    private String accessToken;
    private String tokenType = "Bearer";
    private long expiresIn;
    private UserResponse user;

    public static AuthResponse of(String accessToken, long expiresInSeconds, UserResponse user) {
        AuthResponse response = new AuthResponse();
        response.accessToken = accessToken;
        response.expiresIn = expiresInSeconds;
        response.user = user;
        return response;
    }

    public String getAccessToken() {
        return accessToken;
    }

    public String getTokenType() {
        return tokenType;
    }

    public long getExpiresIn() {
        return expiresIn;
    }

    public UserResponse getUser() {
        return user;
    }
}
