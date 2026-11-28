package com.campuscourier.rider.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * JSON body for POST /api/riders.
 * Only client-supplied data: id is database-generated and every new
 * rider starts available, so neither may (nor need) be provided.
 */
public class CreateRiderRequest {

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
