package com.campuscourier.rider.service;

import com.campuscourier.common.exception.RiderHasActiveParcelsException;
import com.campuscourier.common.exception.RiderNotFoundException;
import com.campuscourier.parcel.dto.ParcelResponse;
import com.campuscourier.parcel.model.DeliveryStatus;
import com.campuscourier.parcel.repository.ParcelRepository;
import com.campuscourier.rider.dto.CreateRiderRequest;
import com.campuscourier.rider.dto.RiderResponse;
import com.campuscourier.rider.dto.UpdateRiderRequest;
import com.campuscourier.rider.model.DispatchRider;
import com.campuscourier.rider.repository.DispatchRiderRepository;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Rider business logic. Mirrors ParcelService: the controller handles
 * HTTP, the repositories handle SQL, everything in between lives here.
 */
@Service
public class RiderService {

    /** Parcel statuses that keep a rider busy. Shared with ParcelService. */
    public static final Set<DeliveryStatus> ACTIVE_STATUSES =
            EnumSet.of(DeliveryStatus.ASSIGNED, DeliveryStatus.PICKED_UP, DeliveryStatus.IN_TRANSIT);

    private final DispatchRiderRepository riderRepository;
    private final ParcelRepository parcelRepository;

    public RiderService(DispatchRiderRepository riderRepository,
                        ParcelRepository parcelRepository) {
        this.riderRepository = riderRepository;
        this.parcelRepository = parcelRepository;
    }

    /**
     * Registers a rider. The entity constructor marks every new rider
     * available — the client cannot (and need not) provide it.
     */
    @Transactional
    public RiderResponse register(CreateRiderRequest request) {
        DispatchRider rider = new DispatchRider(
                request.getFullName(), request.getPhoneNumber());
        return RiderResponse.from(riderRepository.save(rider));
    }

    @Transactional(readOnly = true)
    public List<RiderResponse> findAll() {
        return riderRepository.findAll()
                .stream()
                .map(RiderResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public RiderResponse findById(UUID id) {
        return RiderResponse.from(findEntityById(id));
    }

    @Transactional(readOnly = true)
    public List<RiderResponse> findAvailable() {
        return riderRepository.findByAvailableTrue()
                .stream()
                .map(RiderResponse::from)
                .toList();
    }

    @Transactional
    public RiderResponse update(UUID id, UpdateRiderRequest request) {
        DispatchRider rider = findEntityById(id);
        rider.setFullName(request.getFullName());
        rider.setPhoneNumber(request.getPhoneNumber());
        // Managed entity inside a transaction: Hibernate flushes on commit.
        return RiderResponse.from(rider);
    }

    /**
     * Deletes a rider ONLY if no parcels reference them. Active parcels
     * block with a 409; delivered/cancelled history blocks with a 409 too —
     * the foreign key would reject the delete anyway, and history must
     * never be silently rewritten or orphaned.
     */
    @Transactional
    public void delete(UUID id) {
        DispatchRider rider = findEntityById(id);
        if (parcelRepository.existsByRiderIdAndStatusIn(id, ACTIVE_STATUSES)) {
            throw new RiderHasActiveParcelsException(
                    "Cannot delete rider with active parcels: " + id);
        }
        if (parcelRepository.existsByRiderId(id)) {
            throw new RiderHasActiveParcelsException(
                    "Cannot delete rider with parcel history: " + id);
        }
        riderRepository.delete(rider);
    }

    /**
     * Parcel history of one rider, newest API contract first: plain
     * ParcelResponse DTOs (no entities, no lazy-loading surprises).
     */
    @Transactional(readOnly = true)
    public List<ParcelResponse> findParcelsByRider(UUID riderId) {
        findEntityById(riderId); // 404 if the rider does not exist
        return parcelRepository.findByRiderId(riderId)
                .stream()
                .map(ParcelResponse::from)
                .toList();
    }

    private DispatchRider findEntityById(UUID id) {
        return riderRepository.findById(id)
                .orElseThrow(() -> new RiderNotFoundException(
                        "Rider not found with id: " + id));
    }
}
