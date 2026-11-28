package com.campuscourier.parcel.dto;

import com.campuscourier.parcel.model.Parcel;
import com.campuscourier.parcel.model.ParcelStatusHistory;
import com.campuscourier.rider.dto.RiderResponse;
import java.util.List;

/**
 * Full tracking view: parcel details + assigned rider (if any) +
 * chronological status history. Returned by
 * GET /api/parcels/track/{trackingId}.
 */
public class TrackingResponse {

    private ParcelResponse parcel;
    private RiderResponse rider;
    private List<StatusHistoryResponse> history;

    public static TrackingResponse from(Parcel parcel, List<ParcelStatusHistory> history) {
        TrackingResponse dto = new TrackingResponse();
        dto.parcel = ParcelResponse.from(parcel);
        // Rider is optional: a PENDING parcel has none (null in JSON).
        // Read inside the service transaction so the lazy proxy resolves.
        dto.rider = parcel.getRider() != null
                ? RiderResponse.from(parcel.getRider())
                : null;
        dto.history = history.stream()
                .map(StatusHistoryResponse::from)
                .toList();
        return dto;
    }

    public ParcelResponse getParcel() {
        return parcel;
    }

    public RiderResponse getRider() {
        return rider;
    }

    public List<StatusHistoryResponse> getHistory() {
        return history;
    }
}
