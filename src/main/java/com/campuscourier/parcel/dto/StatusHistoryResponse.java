package com.campuscourier.parcel.dto;

import com.campuscourier.parcel.model.DeliveryStatus;
import com.campuscourier.parcel.model.ParcelStatusHistory;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * One entry of a parcel's tracking trail. Built from the entity, never
 * the entity itself — the lazy parcel link stays out of the JSON.
 */
public class StatusHistoryResponse {

    private UUID id;
    private DeliveryStatus status;
    private String description;
    private LocalDateTime changedAt;

    public static StatusHistoryResponse from(ParcelStatusHistory history) {
        StatusHistoryResponse dto = new StatusHistoryResponse();
        dto.id = history.getId();
        dto.status = history.getStatus();
        dto.description = history.getDescription();
        dto.changedAt = history.getChangedAt();
        // NOTE: history.getParcel() is deliberately untouched — reading it
        // would trigger a lazy load for data the client already has.
        return dto;
    }

    public UUID getId() {
        return id;
    }

    public DeliveryStatus getStatus() {
        return status;
    }

    public String getDescription() {
        return description;
    }

    public LocalDateTime getChangedAt() {
        return changedAt;
    }
}
