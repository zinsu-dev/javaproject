package com.campuscourier.pricing.dto;

import com.campuscourier.parcel.model.Parcel;
import com.campuscourier.parcel.model.ParcelType;
import java.math.BigDecimal;

/**
 * Itemized delivery quote. Every amount is BigDecimal (serializes as a
 * JSON number) so the frontend can display the exact breakdown:
 * handling + weight + distance = base, plus express surcharge if any.
 */
public class PricingResponse {

    private String trackingId;
    private ParcelType parcelType;
    private BigDecimal weight;
    private BigDecimal distanceInKm;
    private BigDecimal handlingFee;
    private BigDecimal weightCharge;
    private BigDecimal distanceCharge;
    private BigDecimal expressSurcharge;
    private BigDecimal totalFee;
    private String currency;

    public static PricingResponse from(Parcel parcel,
                                       BigDecimal distanceInKm,
                                       BigDecimal handlingFee,
                                       BigDecimal weightCharge,
                                       BigDecimal distanceCharge,
                                       BigDecimal expressSurcharge,
                                       BigDecimal totalFee,
                                       String currency) {
        PricingResponse dto = new PricingResponse();
        dto.trackingId = parcel.getTrackingId();
        dto.parcelType = parcel.getParcelType();
        dto.weight = parcel.getWeight();
        dto.distanceInKm = distanceInKm;
        dto.handlingFee = handlingFee;
        dto.weightCharge = weightCharge;
        dto.distanceCharge = distanceCharge;
        dto.expressSurcharge = expressSurcharge;
        dto.totalFee = totalFee;
        dto.currency = currency;
        return dto;
    }

    public String getTrackingId() {
        return trackingId;
    }

    public ParcelType getParcelType() {
        return parcelType;
    }

    public BigDecimal getWeight() {
        return weight;
    }

    public BigDecimal getDistanceInKm() {
        return distanceInKm;
    }

    public BigDecimal getHandlingFee() {
        return handlingFee;
    }

    public BigDecimal getWeightCharge() {
        return weightCharge;
    }

    public BigDecimal getDistanceCharge() {
        return distanceCharge;
    }

    public BigDecimal getExpressSurcharge() {
        return expressSurcharge;
    }

    public BigDecimal getTotalFee() {
        return totalFee;
    }

    public String getCurrency() {
        return currency;
    }
}
