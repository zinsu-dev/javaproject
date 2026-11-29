package com.campuscourier.parcel.repository;

import com.campuscourier.parcel.model.DeliveryStatus;
import com.campuscourier.parcel.model.Parcel;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/**
 * Parcel database access. No implementation needed — Spring Data JPA
 * builds it at startup. Method names become queries automatically:
 * findByTrackingId -> SELECT ... WHERE tracking_id = ?
 */
@Repository
public interface ParcelRepository extends JpaRepository<Parcel, UUID> {

    Optional<Parcel> findByTrackingId(String trackingId);

    boolean existsByTrackingId(String trackingId);

    /** All parcels owned by one customer (newest API contract: DTOs). */
    List<Parcel> findByOwnerId(UUID ownerId);

    /** All parcels (active or historical) ever assigned to a rider. */
    List<Parcel> findByRiderId(UUID riderId);

    boolean existsByRiderId(UUID riderId);

    /**
     * Used for rider-availability rules: a rider with ANY parcel in one
     * of these statuses must stay unavailable.
     */
    boolean existsByRiderIdAndStatusIn(UUID riderId, Collection<DeliveryStatus> statuses);
}
