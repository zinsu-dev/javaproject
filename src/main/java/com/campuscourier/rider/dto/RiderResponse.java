package com.campuscourier.rider.dto;

import com.campuscourier.rider.model.DispatchRider;
import java.util.UUID;

/**
 * JSON returned by every rider endpoint. Built from the entity, never
 * the entity itself — the API shape stays stable even if the database
 * mapping changes.
 */
public class RiderResponse {

    private UUID id;
    private String fullName;
    private String phoneNumber;
    private Boolean available;

    public static RiderResponse from(DispatchRider rider) {
        RiderResponse dto = new RiderResponse();
        dto.id = rider.getId();
        dto.fullName = rider.getFullName();
        dto.phoneNumber = rider.getPhoneNumber();
        dto.available = rider.isAvailable();
        return dto;
    }

    public UUID getId() {
        return id;
    }

    public String getFullName() {
        return fullName;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public Boolean getAvailable() {
        return available;
    }
}
