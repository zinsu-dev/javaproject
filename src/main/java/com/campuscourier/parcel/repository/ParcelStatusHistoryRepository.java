package com.campuscourier.parcel.repository;

import com.campuscourier.parcel.model.ParcelStatusHistory;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/**
 * Status-history access. The finder returns one parcel's trail oldest
 * first (id as tiebreak: two events in the same microsecond still come
 * out in insertion order).
 */
@Repository
public interface ParcelStatusHistoryRepository extends JpaRepository<ParcelStatusHistory, UUID> {

    List<ParcelStatusHistory> findByParcelIdOrderByChangedAtAscIdAsc(UUID parcelId);

    /**
     * Removes a parcel's whole trail. Only used when the parcel itself
     * is deleted (history rows cannot outlive their parcel — FK).
     */
    void deleteByParcelId(UUID parcelId);
}
