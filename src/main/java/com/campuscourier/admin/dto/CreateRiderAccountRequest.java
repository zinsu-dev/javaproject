package com.campuscourier.admin.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.UUID;

/**
 * JSON body for POST /api/admin/riders (ADMIN only): creates BOTH the
 * operational DispatchRider profile and its RIDER login, already linked.
 * The trusted channel for bringing riders (and, via bootstrap, the first
 * admin) into the system — never the public register endpoint.
 */
public class CreateRiderAccountRequest {

    @NotBlank(message = "fullName must not be blank")
    @Size(max = 100, message = "fullName must be at most 100 characters")
    private String fullName;

    @NotBlank(message = "phoneNumber must not be blank")
    @Size(max = 30, message = "phoneNumber must be at most 30 characters")
    private String phoneNumber;

    @NotBlank(message = "email must not be blank")
    @Email(message = "email must be a valid email address")
    @Size(max = 255, message = "email must be at most 255 characters")
    private String email;

    @NotBlank(message = "password must not be blank")
    @Size(min = 8, max = 100, message = "password must be between 8 and 100 characters")
    private String password;

    /** Optional: link to an EXISTING unlinked profile instead of creating one. */
    private UUID dispatchRiderId;

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public void setPhoneNumber(String phoneNumber) {
        this.phoneNumber = phoneNumber;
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

    public UUID getDispatchRiderId() {
        return dispatchRiderId;
    }

    public void setDispatchRiderId(UUID dispatchRiderId) {
        this.dispatchRiderId = dispatchRiderId;
    }
}
