package com.campuscourier.parcel.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.campuscourier.common.exception.ParcelAlreadyAssignedException;
import com.campuscourier.common.exception.RiderUnavailableException;
import com.campuscourier.parcel.dto.ParcelResponse;
import com.campuscourier.parcel.model.DeliveryStatus;
import com.campuscourier.parcel.model.DocumentParcel;
import com.campuscourier.parcel.model.Parcel;
import com.campuscourier.parcel.repository.ParcelRepository;
import com.campuscourier.rider.model.DispatchRider;
import com.campuscourier.rider.repository.DispatchRiderRepository;
import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

/**
 * Assignment against a REAL database (H2 here; same JPA code that runs
 * on PostgreSQL). @Transactional rolls every test back, so tests never
 * pollute each other.
 *
 * WHY THIS EXISTS: unit tests prove the branches; only a real database
 * proves ATOMICITY — that a failed assignment leaves BOTH rows
 * untouched (no half-written parcel-rider link).
 */
@SpringBootTest
@Transactional
class ParcelAssignmentIntegrationTest {

    @Autowired
    private ParcelService parcelService;

    @Autowired
    private ParcelRepository parcelRepository;

    @Autowired
    private DispatchRiderRepository riderRepository;

    private Parcel savedParcel() {
        DocumentParcel parcel = new DocumentParcel(
                "Ama", "Kofi", "Hall A", "Library", new BigDecimal("2.000"));
        return parcelRepository.saveAndFlush(parcel);
    }

    private DispatchRider savedRider() {
        return riderRepository.saveAndFlush(new DispatchRider("Yaw Mensah", "0244123456"));
    }

    @Test
    void assignPersistsBothSides() {
        Parcel parcel = savedParcel();
        DispatchRider rider = savedRider();

        ParcelResponse response = parcelService.assignRider(parcel.getId(), rider.getId());

        assertEquals(DeliveryStatus.ASSIGNED, response.getStatus());

        Parcel reloadedParcel = parcelRepository.findById(parcel.getId()).orElseThrow();
        DispatchRider reloadedRider = riderRepository.findById(rider.getId()).orElseThrow();
        assertEquals(DeliveryStatus.ASSIGNED, reloadedParcel.getStatus());
        assertEquals(rider.getId(), reloadedParcel.getRider().getId());
        assertEquals(Boolean.FALSE, reloadedRider.isAvailable());
    }

    @Test
    void failedAssignmentLeavesBothSidesUntouched() {
        Parcel parcel = savedParcel();
        DispatchRider busy = savedRider();
        busy.setAvailable(Boolean.FALSE);
        riderRepository.saveAndFlush(busy);

        assertThrows(RiderUnavailableException.class,
                () -> parcelService.assignRider(parcel.getId(), busy.getId()));

        // Transaction rolled back: parcel still PENDING + riderless,
        // rider still (only) marked unavailable — no link was created.
        Parcel reloadedParcel = parcelRepository.findById(parcel.getId()).orElseThrow();
        assertEquals(DeliveryStatus.PENDING, reloadedParcel.getStatus());
        assertTrue(reloadedParcel.getRider() == null);
    }

    @Test
    void secondAssignmentOfSameParcelIsRejected() {
        Parcel parcel = savedParcel();
        DispatchRider first = savedRider();
        DispatchRider second = riderRepository.saveAndFlush(
                new DispatchRider("Esi Owusu", "0200000001"));

        parcelService.assignRider(parcel.getId(), first.getId());

        assertThrows(ParcelAlreadyAssignedException.class,
                () -> parcelService.assignRider(parcel.getId(), second.getId()));

        // Second rider was never touched.
        assertEquals(Boolean.TRUE,
                riderRepository.findById(second.getId()).orElseThrow().isAvailable());
    }

    @Test
    void riderFreedWhenParcelReachesTerminalState() {
        Parcel parcel = savedParcel();
        DispatchRider rider = savedRider();
        parcelService.assignRider(parcel.getId(), rider.getId());

        // Simulate what the delivery-status flow (later phase) will do:
        // mark the parcel terminal, then refresh the rider.
        Parcel managed = parcelRepository.findById(parcel.getId()).orElseThrow();
        managed.setStatus(DeliveryStatus.DELIVERED);
        parcelRepository.saveAndFlush(managed);

        parcelService.refreshRiderAvailability(rider.getId());

        assertEquals(Boolean.TRUE,
                riderRepository.findById(rider.getId()).orElseThrow().isAvailable());
    }

    @Test
    void riderStaysBusyWhileAnotherParcelIsActive() {
        Parcel first = savedParcel();
        DocumentParcel second = new DocumentParcel(
                "A", "B", "X", "Y", new BigDecimal("1.000"));
        parcelRepository.saveAndFlush(second);
        DispatchRider rider = savedRider();
        parcelService.assignRider(first.getId(), rider.getId());

        // First parcel delivered, but the rider still owns the second one
        // (assigned directly for this scenario).
        Parcel managedFirst = parcelRepository.findById(first.getId()).orElseThrow();
        managedFirst.setStatus(DeliveryStatus.DELIVERED);
        Parcel managedSecond = parcelRepository.findById(second.getId()).orElseThrow();
        managedSecond.setRider(riderRepository.findById(rider.getId()).orElseThrow());
        managedSecond.setStatus(DeliveryStatus.IN_TRANSIT);
        parcelRepository.saveAndFlush(managedFirst);
        parcelRepository.saveAndFlush(managedSecond);

        parcelService.refreshRiderAvailability(rider.getId());

        assertEquals(Boolean.FALSE,
                riderRepository.findById(rider.getId()).orElseThrow().isAvailable());
    }

    @Test
    void deletingAssignedParcelFreesIdleRider() {
        Parcel parcel = savedParcel();
        DispatchRider rider = savedRider();
        parcelService.assignRider(parcel.getId(), rider.getId());
        UUID riderId = rider.getId();

        parcelService.delete(parcel.getId());

        assertEquals(Boolean.TRUE,
                riderRepository.findById(riderId).orElseThrow().isAvailable());
    }
}
