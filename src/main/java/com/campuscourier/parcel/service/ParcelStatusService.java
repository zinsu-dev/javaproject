package com.campuscourier.parcel.service;

import com.campuscourier.common.exception.InvalidStatusTransitionException;
import com.campuscourier.common.exception.ParcelNotFoundException;
import com.campuscourier.common.exception.RiderRequiredException;
import com.campuscourier.parcel.dto.ParcelResponse;
import com.campuscourier.parcel.dto.StatusHistoryResponse;
import com.campuscourier.parcel.dto.TrackingResponse;
import com.campuscourier.parcel.dto.UpdateParcelStatusRequest;
import com.campuscourier.parcel.model.DeliveryStatus;
import com.campuscourier.parcel.model.Parcel;
import com.campuscourier.parcel.model.ParcelStatusHistory;
import com.campuscourier.parcel.repository.ParcelRepository;
import com.campuscourier.parcel.repository.ParcelStatusHistoryRepository;
import com.campuscourier.user.model.User;
import com.campuscourier.user.model.UserRole;
import java.util.List;
import java.util.UUID;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * The ONLY place (besides creation and assignment) that changes parcel
 * status. Centralizing transitions here guarantees every change is
 * validated, recorded in history, reflected in rider availability —
 * AND authorized: callers pass the requesting user, and customers can
 * never move a status (controller roles + the guard below agree).
 *
 * Lifecycle enforced:
 *   PENDING → ASSIGNED (assignment flow only, never here)
 *   PENDING → CANCELLED
 *   ASSIGNED → PICKED_UP | CANCELLED
 *   PICKED_UP → IN_TRANSIT | CANCELLED
 *   IN_TRANSIT → DELIVERED | CANCELLED
 *   DELIVERED / CANCELLED → terminal, nothing may follow.
 */
@Service
public class ParcelStatusService {

    private final ParcelRepository parcelRepository;
    private final ParcelStatusHistoryRepository historyRepository;
    private final ParcelService parcelService;

    public ParcelStatusService(ParcelRepository parcelRepository,
                               ParcelStatusHistoryRepository historyRepository,
                               ParcelService parcelService) {
        this.parcelRepository = parcelRepository;
        this.historyRepository = historyRepository;
        this.parcelService = parcelService;
    }

    /**
     * Validates and applies one status step. Parcel update + history row
     * + (on terminal states) rider refresh all happen in ONE transaction:
     * either everything is written or nothing is.
     */
    @Transactional
    public ParcelResponse changeStatus(UUID parcelId, UpdateParcelStatusRequest request, User user) {
        if (user == null || user.getRole() == UserRole.CUSTOMER) {
            // Customers track their parcels but never move them; riders
            // move only parcels assigned to them (checked below).
            throw new AccessDeniedException("Only staff may change parcel status.");
        }
        Parcel parcel = parcelService.findAccessibleParcel(parcelId, user);

        DeliveryStatus from = parcel.getStatus();
        DeliveryStatus to = request.getStatus();
        validateTransition(parcel, from, to);

        parcel.setStatus(to);
        // History FIRST, parcel row second: if the audit write fails we
        // fail fast without touching the parcel — same-transaction
        // rollback then guarantees neither is left half-written.
        historyRepository.save(new ParcelStatusHistory(
                parcel, to, describeTransition(request.getDescription(), to)));
        parcelRepository.save(parcel);

        // Terminal parcel: its rider may become free — but only when no
        // other active parcel references them (checked by query).
        if (to.isTerminal() && parcel.getRider() != null) {
            parcelService.refreshRiderAvailability(parcel.getRider().getId());
        }
        return ParcelResponse.from(parcel);
    }

    /** Full chronological trail of one parcel the requester may see. */
    @Transactional(readOnly = true)
    public List<StatusHistoryResponse> getHistory(UUID parcelId, User user) {
        Parcel parcel = parcelService.findAccessibleParcel(parcelId, user);
        return historyRepository.findByParcelIdOrderByChangedAtAscIdAsc(parcel.getId())
                .stream()
                .map(StatusHistoryResponse::from)
                .toList();
    }

    /**
     * Tracking view: parcel + rider (if assigned) + full history.
     * Read inside one transaction so the lazy rider proxy resolves.
     * Customers see only their OWN parcels; riders only theirs.
     */
    @Transactional(readOnly = true)
    public TrackingResponse trackByTrackingId(String trackingId, User user) {
        Parcel parcel = parcelService.findAccessibleByTrackingId(trackingId, user);
        List<ParcelStatusHistory> history =
                historyRepository.findByParcelIdOrderByChangedAtAscIdAsc(parcel.getId());
        return TrackingResponse.from(parcel, history);
    }

    private void validateTransition(Parcel parcel, DeliveryStatus from, DeliveryStatus to) {
        // Same state is not a transition — reject as a client mistake.
        if (from == to) {
            throw new InvalidStatusTransitionException(
                    "Parcel is already " + from + ".");
        }
        // Terminal states are final: delivered/cancelled history is immutable.
        if (from.isTerminal()) {
            throw new InvalidStatusTransitionException(
                    "Cannot change status from terminal state " + from + ".");
        }
        // ASSIGNED is granted exclusively by the assignment flow, which
        // also links the rider. This endpoint must never assign blindly.
        if (to == DeliveryStatus.ASSIGNED) {
            throw new InvalidStatusTransitionException(
                    "Assign a parcel via POST /api/parcels/{id}/assign/{riderId}, not via status update.");
        }
        // Is this step legal in the lifecycle at all? Checked before
        // preconditions so an impossible move is reported as impossible,
        // not as a missing rider.
        boolean allowed = switch (from) {
            case PENDING -> to == DeliveryStatus.CANCELLED;
            case ASSIGNED -> to == DeliveryStatus.PICKED_UP || to == DeliveryStatus.CANCELLED;
            case PICKED_UP -> to == DeliveryStatus.IN_TRANSIT || to == DeliveryStatus.CANCELLED;
            case IN_TRANSIT -> to == DeliveryStatus.DELIVERED || to == DeliveryStatus.CANCELLED;
            case DELIVERED, CANCELLED -> false; // unreachable (terminal guard above)
        };
        if (!allowed) {
            throw new InvalidStatusTransitionException(
                    "Cannot change parcel status from " + from + " to " + to + ".");
        }
        // Delivery progression requires a rider on the parcel. Only a
        // riderless PENDING parcel may be cancelled.
        if (parcel.getRider() == null && to != DeliveryStatus.CANCELLED) {
            throw new RiderRequiredException(
                    "Parcel has no assigned rider; only CANCELLED is allowed from " + from + ".");
        }
    }

    private String describeTransition(String clientDescription, DeliveryStatus to) {
        if (clientDescription != null && !clientDescription.isBlank()) {
            return clientDescription;
        }
        return "Status changed to " + to;
    }
}
