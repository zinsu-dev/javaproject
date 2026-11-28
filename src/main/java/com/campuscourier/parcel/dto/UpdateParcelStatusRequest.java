package com.campuscourier.parcel.dto;

import com.campuscourier.parcel.model.DeliveryStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * JSON body for PATCH /api/parcels/{id}/status.
 * Example: { "status": "PICKED_UP", "description": "Collected from Hall A" }.
 * The parcel id comes from the URL, history id/timestamps are backend-
 * generated — none of them are accepted here.
 */
public class UpdateParcelStatusRequest {

    @NotNull(message = "status is required")
    private DeliveryStatus status;

    @Size(max = 500, message = "description must be at most 500 characters")
    private String description;

    public DeliveryStatus getStatus() {
        return status;
    }

    public void setStatus(DeliveryStatus status) {
        this.status = status;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }
}
