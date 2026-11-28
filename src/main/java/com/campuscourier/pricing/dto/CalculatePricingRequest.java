package com.campuscourier.pricing.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import java.util.UUID;

/**
 * JSON body for POST /api/pricing/calculate.
 * The handling fee is NEVER accepted from the client — it is read from
 * the stored parcel via its polymorphic calculateHandlingFee().
 */
public class CalculatePricingRequest {

    @NotNull(message = "parcelId is required")
    private UUID parcelId;

    @NotNull(message = "distanceInKm is required")
    @Positive(message = "distanceInKm must be greater than zero")
    private BigDecimal distanceInKm;

    /** False when omitted: standard delivery has no surcharge. */
    private boolean express;

    public UUID getParcelId() {
        return parcelId;
    }

    public void setParcelId(UUID parcelId) {
        this.parcelId = parcelId;
    }

    public BigDecimal getDistanceInKm() {
        return distanceInKm;
    }

    public void setDistanceInKm(BigDecimal distanceInKm) {
        this.distanceInKm = distanceInKm;
    }

    public boolean isExpress() {
        return express;
    }

    public void setExpress(boolean express) {
        this.express = express;
    }
}
