package com.campuscourier.rider.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * JSON body for PUT /api/riders/{id}.
 * Availability is intentionally absent: riders become unavailable
 * through parcel assignment and available again when their parcels
 * reach a terminal state — never by direct client request.
 */
public class UpdateRiderRequest {

    @NotBlank(message = "fullName must not be blank")
    @Size(max = 100, message = "fullName must be at most 100 characters")
    private String fullName;

    @NotBlank(message = "phoneNumber must not be blank")
    @Size(max = 30, message = "phoneNumber must be at most 30 characters")
    private String phoneNumber;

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
}
