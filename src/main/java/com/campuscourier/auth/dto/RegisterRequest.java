package com.campuscourier.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * JSON body for POST /api/auth/register.
 * There is deliberately NO role field: registration ALWAYS creates a
 * CUSTOMER. An attacker adding "role":"ADMIN" to the JSON changes
 * nothing (unknown fields are ignored / the service never reads one).
 */
public class RegisterRequest {

    @NotBlank(message = "fullName must not be blank")
    @Size(max = 100, message = "fullName must be at most 100 characters")
    private String fullName;

    @NotBlank(message = "email must not be blank")
    @Email(message = "email must be a valid email address")
    @Size(max = 255, message = "email must be at most 255 characters")
    private String email;

    @NotBlank(message = "password must not be blank")
    @Size(min = 8, max = 100, message = "password must be between 8 and 100 characters")
    private String password;

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }
}
