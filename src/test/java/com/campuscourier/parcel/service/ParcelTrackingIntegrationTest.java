package com.campuscourier.parcel.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.campuscourier.common.exception.InvalidStatusTransitionException;
import com.campuscourier.parcel.dto.CreateParcelRequest;
import com.campuscourier.parcel.dto.ParcelResponse;
import com.campuscourier.parcel.dto.StatusHistoryResponse;
import com.campuscourier.parcel.model.ParcelType;
import com.campuscourier.parcel.dto.TrackingResponse;
import com.campuscourier.parcel.dto.UpdateParcelStatusRequest;
import com.campuscourier.parcel.model.DeliveryStatus;
import com.campuscourier.parcel.model.DocumentParcel;
import com.campuscourier.parcel.model.Parcel;
import com.campuscourier.parcel.repository.ParcelRepository;
import com.campuscourier.parcel.repository.ParcelStatusHistoryRepository;
import com.campuscourier.rider.model.DispatchRider;
import com.campuscourier.rider.repository.DispatchRiderRepository;
import com.campuscourier.support.TestUsers;
import com.campuscourier.user.model.User;
import com.campuscourier.user.repository.UserRepository;
import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

/**
 * Full lifecycle against a REAL database (H2 here; same JPA code that
 * runs on PostgreSQL). @Transactional rolls every test back.
 *
 * Proves what unit tests cannot: Flyway V2 applied, history rows really
 * persist with backend timestamps, ordering holds in SQL, and tracking
 * joins parcel + rider + history correctly.
 */
@SpringBootTest
@Transactional
class ParcelTrackingIntegrationTest {

    @Autowired
    private ParcelService parcelService;

    @Autowired
    private ParcelStatusService statusService;

    @Autowired
    private ParcelRepository parcelRepository;

    @Autowired
    private ParcelStatusHistoryRepository historyRepository;

    @Autowired
    private DispatchRiderRepository riderRepository;

    @Autowired
    private UserRepository userRepository;

    private User savedAdmin() {
        return userRepository.saveAndFlush(TestUsers.admin());
    }

    private Parcel savedParcel() {
        return parcelRepository.saveAndFlush(new DocumentParcel(
                "Ama", "Kofi", "Hall A", "Library", new BigDecimal("2.000")));
    }

    private DispatchRider savedRider() {
        return riderRepository.saveAndFlush(new DispatchRider("Yaw Mensah", "0244123456"));
    }

    private void moveTo(Parcel parcel, DeliveryStatus status, User admin) {
        UpdateParcelStatusRequest request = new UpdateParcelStatusRequest();
        request.setStatus(status);
        statusService.changeStatus(parcel.getId(), request, admin);
    }

    @Test
    void fullLifecycleProducesChronologicalHistory() {
        Parcel parcel = savedParcel();
        DispatchRider rider = savedRider();
        User admin = savedAdmin();

        // Trail starts empty: creation in Phase 4/5 services writes it,
        // but this direct repository save bypasses the service on purpose
        // so each step below is asserted in isolation.
        assertTrue(historyRepository
                .findByParcelIdOrderByChangedAtAscIdAsc(parcel.getId()).isEmpty());

        parcelService.assignRider(parcel.getId(), rider.getId());
        moveTo(parcel, DeliveryStatus.PICKED_UP, admin);
        moveTo(parcel, DeliveryStatus.IN_TRANSIT, admin);
        moveTo(parcel, DeliveryStatus.DELIVERED, admin);

        List<StatusHistoryResponse> history =
                statusService.getHistory(parcel.getId(), admin);

        // Oldest first, every step exactly once.
        assertEquals(
                List.of(DeliveryStatus.ASSIGNED, DeliveryStatus.PICKED_UP,
                        DeliveryStatus.IN_TRANSIT, DeliveryStatus.DELIVERED),
                history.stream().map(StatusHistoryResponse::getStatus).collect(Collectors.toList()));

        // Backend timestamps: present and non-decreasing.
        for (int i = 0; i < history.size(); i++) {
            assertTrue(history.get(i).getChangedAt() != null);
            if (i > 0) {
                assertTrue(!history.get(i).getChangedAt()
                        .isBefore(history.get(i - 1).getChangedAt()));
            }
        }

        // Rider freed by the DELIVERED step (no other active parcels).
        assertEquals(Boolean.TRUE,
                riderRepository.findById(rider.getId()).orElseThrow().isAvailable());
    }

    @Test
    void creationAndAssignmentTrailInServiceFlow() {
        // Through the real service: create writes PENDING, assign appends.
        CreateParcelRequest request = new CreateParcelRequest();
        request.setParcelType(ParcelType.DOCUMENT);
        request.setSenderName("Ama");
        request.setRecipientName("Kofi");
        request.setPickupLocation("Hall A");
        request.setDestination("Library");
        request.setWeight(new BigDecimal("1.000"));
        User owner = userRepository.saveAndFlush(TestUsers.customer());
        ParcelResponse created = parcelService.create(request, owner);
        DispatchRider rider = savedRider();
        parcelService.assignRider(created.getId(), rider.getId());

        List<StatusHistoryResponse> history = statusService.getHistory(created.getId(), savedAdmin());

        assertEquals(2, history.size());
        assertEquals(DeliveryStatus.PENDING, history.get(0).getStatus());
        assertEquals(DeliveryStatus.ASSIGNED, history.get(1).getStatus());
        assertEquals("Parcel registered", history.get(0).getDescription());
        assertTrue(history.get(1).getDescription().contains("Yaw Mensah"));
    }

    @Test
    void trackingReturnsParcelRiderAndHistory() {
        Parcel parcel = savedParcel();
        DispatchRider rider = savedRider();
        User admin = savedAdmin();
        parcelService.assignRider(parcel.getId(), rider.getId());
        moveTo(parcel, DeliveryStatus.PICKED_UP, admin);

        TrackingResponse tracking =
                statusService.trackByTrackingId(parcel.getTrackingId(), admin);

        assertEquals(parcel.getId(), tracking.getParcel().getId());
        assertEquals(DeliveryStatus.PICKED_UP, tracking.getParcel().getStatus());
        assertEquals("Yaw Mensah", tracking.getRider().getFullName());
        assertEquals(
                List.of(DeliveryStatus.ASSIGNED, DeliveryStatus.PICKED_UP),
                tracking.getHistory().stream()
                        .map(StatusHistoryResponse::getStatus)
                        .collect(Collectors.toList()));
    }

    @Test
    void trackingPendingParcelHasNoRider() {
        Parcel parcel = savedParcel();
        User admin = savedAdmin();

        TrackingResponse tracking =
                statusService.trackByTrackingId(parcel.getTrackingId(), admin);

        assertTrue(tracking.getRider() == null);
        assertEquals(DeliveryStatus.PENDING, tracking.getParcel().getStatus());
    }

    @Test
    void invalidTransitionReachesDatabaseUnchanged() {
        Parcel parcel = savedParcel();
        User admin = savedAdmin();

        assertThrows(InvalidStatusTransitionException.class, () ->
                statusService.changeStatus(parcel.getId(), toStatus(DeliveryStatus.DELIVERED), admin));

        // Rejected before any write: status and trail untouched.
        assertEquals(DeliveryStatus.PENDING,
                parcelRepository.findById(parcel.getId()).orElseThrow().getStatus());
        assertTrue(historyRepository
                .findByParcelIdOrderByChangedAtAscIdAsc(parcel.getId()).isEmpty());
    }

    @Test
    void cancellationFreesRider() {
        Parcel parcel = savedParcel();
        DispatchRider rider = savedRider();
        User admin = savedAdmin();
        parcelService.assignRider(parcel.getId(), rider.getId());
        moveTo(parcel, DeliveryStatus.PICKED_UP, admin);
        moveTo(parcel, DeliveryStatus.CANCELLED, admin);

        assertEquals(Boolean.TRUE,
                riderRepository.findById(rider.getId()).orElseThrow().isAvailable());
        List<StatusHistoryResponse> history = statusService.getHistory(parcel.getId(), admin);
        assertEquals(DeliveryStatus.CANCELLED,
                history.get(history.size() - 1).getStatus());
    }

    private static UpdateParcelStatusRequest toStatus(DeliveryStatus status) {
        UpdateParcelStatusRequest request = new UpdateParcelStatusRequest();
        request.setStatus(status);
        return request;
    }
}
