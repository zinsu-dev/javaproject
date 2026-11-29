package com.campuscourier.parcel.service;

import com.campuscourier.common.exception.DuplicateTrackingIdException;
import com.campuscourier.common.exception.ParcelAlreadyAssignedException;
import com.campuscourier.common.exception.ParcelNotFoundException;
import com.campuscourier.common.exception.RiderNotFoundException;
import com.campuscourier.common.exception.RiderUnavailableException;
import com.campuscourier.parcel.dto.CreateParcelRequest;
import com.campuscourier.parcel.dto.ParcelResponse;
import com.campuscourier.parcel.dto.UpdateParcelRequest;
import com.campuscourier.parcel.factory.ParcelFactory;
import com.campuscourier.parcel.model.DeliveryStatus;
import com.campuscourier.parcel.model.Parcel;
import com.campuscourier.parcel.model.ParcelStatusHistory;
import com.campuscourier.parcel.repository.ParcelRepository;
import com.campuscourier.parcel.repository.ParcelStatusHistoryRepository;
import com.campuscourier.rider.model.DispatchRider;
import com.campuscourier.rider.repository.DispatchRiderRepository;
import com.campuscourier.rider.service.RiderService;
import com.campuscourier.user.model.User;
import com.campuscourier.user.model.UserRole;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Parcel business logic. The controller handles HTTP, the repositories
 * handle SQL — everything in between lives here.
 *
 * TRANSACTIONS: @Transactional on write methods means "all database
 * changes in this method succeed or roll back together". Read methods
 * are marked readOnly so Hibernate skips dirty-checking overhead.
 *
 * OWNERSHIP: parcels belong to the customer who registered them.
 * Single-parcel reads go through findAccessibleParcel(), which grants
 * access to ADMINs, the owning customer, and the assigned rider — and
 * answers 404 to everyone else (so outsiders cannot even learn whether
 * a parcel exists).
 */
@Service
public class ParcelService {

    private final ParcelRepository parcelRepository;
    private final DispatchRiderRepository riderRepository;
    private final ParcelStatusHistoryRepository historyRepository;
    private final ParcelFactory parcelFactory;

    // Constructor injection: dependencies are explicit, and tests can
    // pass Mockito fakes without starting Spring.
    public ParcelService(ParcelRepository parcelRepository,
                         DispatchRiderRepository riderRepository,
                         ParcelStatusHistoryRepository historyRepository,
                         ParcelFactory parcelFactory) {
        this.parcelRepository = parcelRepository;
        this.riderRepository = riderRepository;
        this.historyRepository = historyRepository;
        this.parcelFactory = parcelFactory;
    }

    /**
     * Registers a parcel for an owner: builds the right subclass, links
     * the owner, persists, and returns the response. trackingId and
     * PENDING status are assigned inside the entity constructor — never
     * accepted from the client.
     */
    @Transactional
    public ParcelResponse create(CreateParcelRequest request, User owner) {
        Parcel parcel = parcelFactory.create(
                request.getParcelType(),
                request.getSenderName(),
                request.getRecipientName(),
                request.getPickupLocation(),
                request.getDestination(),
                request.getWeight());
        parcel.setOwner(owner);

        // Tracking ids are random 8-hex strings; a collision is
        // practically impossible, but fail loudly (409) instead of
        // letting the database throw a raw constraint error.
        if (parcelRepository.existsByTrackingId(parcel.getTrackingId())) {
            throw new DuplicateTrackingIdException(
                    "Tracking ID already exists: " + parcel.getTrackingId());
        }

        Parcel saved = parcelRepository.save(parcel);
        // Initial trail entry, same transaction: a parcel is born PENDING.
        // Parcel first (the history row's parcel_id FK needs the saved row).
        historyRepository.save(new ParcelStatusHistory(
                saved, DeliveryStatus.PENDING, "Parcel registered"));
        return ParcelResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public List<ParcelResponse> findAll() {
        return parcelRepository.findAll()
                .stream()
                .map(ParcelResponse::from)
                .toList();
    }

    /** Parcels owned by one customer (CUSTOMER list view). */
    @Transactional(readOnly = true)
    public List<ParcelResponse> findByOwner(User owner) {
        return parcelRepository.findByOwnerId(owner.getId())
                .stream()
                .map(ParcelResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public ParcelResponse findById(UUID id, User requester) {
        return ParcelResponse.from(findAccessibleParcel(id, requester));
    }

    /**
     * Updates the sender-editable delivery details. ADMIN-only endpoint.
     * Status, rider and fees are intentionally not updatable here
     * (later flows own them).
     * No explicit save() call: the entity is managed inside this
     * transaction, so Hibernate flushes the changes automatically.
     */
    @Transactional
    public ParcelResponse update(UUID id, UpdateParcelRequest request) {
        Parcel parcel = findEntityById(id);
        parcel.setSenderName(request.getSenderName());
        parcel.setRecipientName(request.getRecipientName());
        parcel.setPickupLocation(request.getPickupLocation());
        parcel.setDestination(request.getDestination());
        parcel.setWeight(request.getWeight());
        return ParcelResponse.from(parcel);
    }

    @Transactional
    public void delete(UUID id) {
        Parcel parcel = findEntityById(id);
        DispatchRider rider = parcel.getRider();
        // History rows reference the parcel (FK): remove the trail first,
        // then the parcel. Rider rows are never touched by parcel deletion.
        historyRepository.deleteByParcelId(id);
        parcelRepository.delete(parcel);
        // Deleting an assigned parcel frees the rider (if they have no
        // other active parcel) so nobody stays stuck unavailable.
        if (rider != null) {
            refreshRiderAvailability(rider.getId());
        }
    }

    /**
     * Assigns an available rider to a PENDING parcel.
     * ADMIN-only endpoint (see controller).
     *
     * One @Transactional unit: parcel status → ASSIGNED, rider linked,
     * rider → unavailable. If ANY check fails, nothing is written —
     * neither entity is left partially updated.
     */
    @Transactional
    public ParcelResponse assignRider(UUID parcelId, UUID riderId) {
        Parcel parcel = findEntityById(parcelId);
        DispatchRider rider = riderRepository.findById(riderId)
                .orElseThrow(() -> new RiderNotFoundException(
                        "Rider not found with id: " + riderId));

        // Only a fresh PENDING parcel may take a rider. Anything else
        // is already assigned, under delivery, or closed history.
        if (parcel.getStatus() != DeliveryStatus.PENDING) {
            throw new ParcelAlreadyAssignedException(
                    "Parcel " + parcel.getTrackingId() + " is already "
                            + parcel.getStatus() + " and cannot be assigned.");
        }

        // Belt and braces: the flag says available AND no active parcel
        // may reference this rider. If the data ever disagrees, heal the
        // flag and refuse — never dispatch a busy rider.
        if (Boolean.FALSE.equals(rider.isAvailable())
                || parcelRepository.existsByRiderIdAndStatusIn(
                        riderId, RiderService.ACTIVE_STATUSES)) {
            rider.setAvailable(Boolean.FALSE);
            riderRepository.save(rider);
            throw new RiderUnavailableException(
                    "Rider is currently unavailable: " + riderId);
        }

        parcel.setRider(rider);
        parcel.setStatus(DeliveryStatus.ASSIGNED);
        rider.setAvailable(Boolean.FALSE);
        // Trail entry first (fail fast on audit problems), then the rows —
        // one transaction, so all of it commits or none of it does.
        historyRepository.save(new ParcelStatusHistory(
                parcel, DeliveryStatus.ASSIGNED,
                "Assigned to rider " + rider.getFullName()));
        parcelRepository.save(parcel);
        riderRepository.save(rider);
        return ParcelResponse.from(parcel);
    }

    /**
     * Recomputes one rider's availability from their actual parcels:
     * available only when NO active parcel references them.
     *
     * No REST endpoint calls this directly (clients must never flip
     * availability by hand). The delivery-status flow calls it whenever
     * a parcel reaches DELIVERED or CANCELLED — and parcel deletion does
     * too, so freed riders never stay stuck.
     */
    @Transactional
    public void refreshRiderAvailability(UUID riderId) {
        DispatchRider rider = riderRepository.findById(riderId)
                .orElseThrow(() -> new RiderNotFoundException(
                        "Rider not found with id: " + riderId));
        boolean hasActive = parcelRepository.existsByRiderIdAndStatusIn(
                riderId, RiderService.ACTIVE_STATUSES);
        rider.setAvailable(!hasActive);
        riderRepository.save(rider);
    }

    /**
     * Loads a parcel after proving the requester may see it: ADMINs see
     * everything, customers see their OWN parcels, riders see parcels
     * assigned to them. Everyone else gets 404 — indistinguishable from
     * "does not exist", so IDs cannot be probed.
     */
    @Transactional(readOnly = true)
    public Parcel findAccessibleParcel(UUID id, User requester) {
        Parcel parcel = findEntityById(id);
        checkAccess(parcel, requester);
        return parcel;
    }

    /** Same rule as above, looked up by tracking code. */
    @Transactional(readOnly = true)
    public Parcel findAccessibleByTrackingId(String trackingId, User requester) {
        Parcel parcel = parcelRepository.findByTrackingId(trackingId)
                .orElseThrow(() -> new ParcelNotFoundException(
                        "Parcel not found with tracking ID: " + trackingId));
        checkAccess(parcel, requester);
        return parcel;
    }

    private void checkAccess(Parcel parcel, User requester) {
        if (requester == null) {
            throw new ParcelNotFoundException("Parcel not found.");
        }
        if (requester.getRole() == UserRole.ADMIN) {
            return;
        }
        // Email is the stable unique identity (ids may be unsaved in
        // tests, emails never are).
        if (parcel.getOwner() != null
                && parcel.getOwner().getEmail().equalsIgnoreCase(requester.getEmail())) {
            return;
        }
        if (parcel.getRider() != null
                && parcel.getRider().getUser() != null
                && parcel.getRider().getUser().getEmail()
                        .equalsIgnoreCase(requester.getEmail())) {
            return;
        }
        throw new ParcelNotFoundException("Parcel not found.");
    }

    private Parcel findEntityById(UUID id) {
        return parcelRepository.findById(id)
                .orElseThrow(() -> new ParcelNotFoundException(
                        "Parcel not found with id: " + id));
    }
}
