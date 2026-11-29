package com.campuscourier.user.dto;

import com.campuscourier.user.model.User;
import com.campuscourier.user.model.UserRole;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Safe user view for API responses. The password hash is NEVER included —
 * there is simply no field for it, so it cannot leak by accident.
 */
public class UserResponse {

    private UUID id;
    private String fullName;
    private String email;
    private UserRole role;
    private LocalDateTime createdAt;

    public static UserResponse from(User user) {
        UserResponse dto = new UserResponse();
        dto.id = user.getId();
        dto.fullName = user.getFullName();
        dto.email = user.getEmail();
        dto.role = user.getRole();
        dto.createdAt = user.getCreatedAt();
        return dto;
    }

    public UUID getId() {
        return id;
    }

    public String getFullName() {
        return fullName;
    }

    public String getEmail() {
        return email;
    }

    public UserRole getRole() {
        return role;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
