package com.campuscourier.parcel.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.campuscourier.common.exception.InvalidStatusTransitionException;
import com.campuscourier.common.exception.ParcelNotFoundException;
import com.campuscourier.common.exception.RiderRequiredException;
import com.campuscourier.parcel.dto.ParcelResponse;
import com.campuscourier.parcel.dto.TrackingResponse;
import com.campuscourier.parcel.dto.UpdateParcelStatusRequest;
import com.campuscourier.parcel.model.DeliveryStatus;
import com.campuscourier.parcel.model.DocumentParcel;
import com.campuscourier.parcel.model.Parcel;
import com.campuscourier.parcel.model.ParcelStatusHistory;
import com.campuscourier.parcel.repository.ParcelRepository;
import com.campuscourier.parcel.repository.ParcelStatusHistoryRepository;
import com.campuscourier.rider.model.DispatchRider;
import com.campuscourier.support.TestUsers;
import com.campuscourier.user.model.User;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

/**
 * Transition-rule tests WITHOUT Spring or a database: repositories and
 * ParcelService are Mockito fakes. Every lifecycle edge is covered here;
 * the integration test then proves the same rules against real SQL.
 *
 * Access control under test: customers are refused up front (403),
 * admins may move anything, riders only their assigned parcels.
 */
@ExtendWith(MockitoExtension.class)
class ParcelStatusServiceTest {

    @Mock
    private ParcelRepository parcelRepository;

    @Mock
    private ParcelStatusHistoryRepository historyRepository;

    @Mock
    private ParcelService parcelService;

    private ParcelStatusService statusService;

    private static final User ADMIN = TestUsers.admin();
    private static final User CUSTOMER = TestUsers.customer();

    @BeforeEach
    void setUp() {
        statusService = new ParcelStatusService(parcelRepository, historyRepository, parcelService);
    }

    private static DocumentParcel parcelIn(DeliveryStatus status) {
        DocumentParcel parcel =
                new DocumentParcel("A", "B", "X", "Y", new BigDecimal("1"));
        parcel.setStatus(status);
        return parcel;
    }

    private static UpdateParcelStatusRequest to(DeliveryStatus status) {
        UpdateParcelStatusRequest request = new UpdateParcelStatusRequest();
        request.setStatus(status);
        request.setDescription("test move");
        return request;
    }

    /** Access check passes through the ParcelService mock. */
    private Parcel accessible(Parcel parcel, User user) {
        when(parcelService.findAccessibleParcel(eq(parcel.getId()), eq(user)))
                .thenReturn(parcel);
        return parcel;
    }

    @Test
    void assignedToPickedUpSucceeds() {
        DocumentParcel parcel = parcelIn(DeliveryStatus.ASSIGNED);
        parcel.setRider(new DispatchRider("Yaw", "0200000001"));
        accessible(parcel, ADMIN);

        ParcelResponse response =
                statusService.changeStatus(parcel.getId(), to(DeliveryStatus.PICKED_UP), ADMIN);

        assertEquals(DeliveryStatus.PICKED_UP, response.getStatus());
        verify(historyRepository).save(any(ParcelStatusHistory.class));
        // Non-terminal: rider availability untouched.
        verify(parcelService, never()).refreshRiderAvailability(any());
    }

    @Test
    void pickedUpToInTransitSucceeds() {
        DocumentParcel parcel = parcelIn(DeliveryStatus.PICKED_UP);
        parcel.setRider(new DispatchRider("Yaw", "0200000001"));
        accessible(parcel, ADMIN);

        ParcelResponse response =
                statusService.changeStatus(parcel.getId(), to(DeliveryStatus.IN_TRANSIT), ADMIN);

        assertEquals(DeliveryStatus.IN_TRANSIT, response.getStatus());
    }

    @Test
    void inTransitToDeliveredSucceedsAndFreesRider() {
        DocumentParcel parcel = parcelIn(DeliveryStatus.IN_TRANSIT);
        parcel.setRider(new DispatchRider("Yaw", "0200000001"));
        accessible(parcel, ADMIN);

        ParcelResponse response =
                statusService.changeStatus(parcel.getId(), to(DeliveryStatus.DELIVERED), ADMIN);

        assertEquals(DeliveryStatus.DELIVERED, response.getStatus());
        ArgumentCaptor<ParcelStatusHistory> history =
                ArgumentCaptor.forClass(ParcelStatusHistory.class);
        verify(historyRepository).save(history.capture());
        assertEquals(DeliveryStatus.DELIVERED, history.getValue().getStatus());
        assertEquals("test move", history.getValue().getDescription());
        verify(parcelService).refreshRiderAvailability(parcel.getRider().getId());
    }

    @Test
    void cancelFromPendingSucceedsWithoutRider() {
        DocumentParcel parcel = parcelIn(DeliveryStatus.PENDING);
        accessible(parcel, ADMIN);

        ParcelResponse response =
                statusService.changeStatus(parcel.getId(), to(DeliveryStatus.CANCELLED), ADMIN);

        assertEquals(DeliveryStatus.CANCELLED, response.getStatus());
        verify(parcelService, never()).refreshRiderAvailability(any());
    }

    @Test
    void cancelFromAssignedSucceedsAndFreesRider() {
        DocumentParcel parcel = parcelIn(DeliveryStatus.ASSIGNED);
        parcel.setRider(new DispatchRider("Yaw", "0200000001"));
        accessible(parcel, ADMIN);

        ParcelResponse response =
                statusService.changeStatus(parcel.getId(), to(DeliveryStatus.CANCELLED), ADMIN);

        assertEquals(DeliveryStatus.CANCELLED, response.getStatus());
        verify(parcelService).refreshRiderAvailability(parcel.getRider().getId());
    }

    @Test
    void cancelFromPickedUpSucceeds() {
        DocumentParcel parcel = parcelIn(DeliveryStatus.PICKED_UP);
        accessible(parcel, ADMIN);

        assertEquals(DeliveryStatus.CANCELLED, statusService
                .changeStatus(parcel.getId(), to(DeliveryStatus.CANCELLED), ADMIN).getStatus());
    }

    @Test
    void cancelFromInTransitSucceeds() {
        DocumentParcel parcel = parcelIn(DeliveryStatus.IN_TRANSIT);
        accessible(parcel, ADMIN);

        assertEquals(DeliveryStatus.CANCELLED, statusService
                .changeStatus(parcel.getId(), to(DeliveryStatus.CANCELLED), ADMIN).getStatus());
    }

    @Test
    void skipStepIsRejected() {
        DocumentParcel parcel = parcelIn(DeliveryStatus.PENDING);
        accessible(parcel, ADMIN);

        assertThrows(InvalidStatusTransitionException.class, () ->
                statusService.changeStatus(parcel.getId(), to(DeliveryStatus.IN_TRANSIT), ADMIN));
        verify(historyRepository, never()).save(any());
    }

    @Test
    void backwardsMoveIsRejected() {
        DocumentParcel parcel = parcelIn(DeliveryStatus.IN_TRANSIT);
        accessible(parcel, ADMIN);

        assertThrows(InvalidStatusTransitionException.class, () ->
                statusService.changeStatus(parcel.getId(), to(DeliveryStatus.PICKED_UP), ADMIN));
    }

    @Test
    void sameStatusIsRejected() {
        DocumentParcel parcel = parcelIn(DeliveryStatus.ASSIGNED);
        accessible(parcel, ADMIN);

        assertThrows(InvalidStatusTransitionException.class, () ->
                statusService.changeStatus(parcel.getId(), to(DeliveryStatus.ASSIGNED), ADMIN));
    }

    @Test
    void terminalDeliveredRejectsEverything() {
        DocumentParcel parcel = parcelIn(DeliveryStatus.DELIVERED);
        accessible(parcel, ADMIN);

        assertThrows(InvalidStatusTransitionException.class, () ->
                statusService.changeStatus(parcel.getId(), to(DeliveryStatus.IN_TRANSIT), ADMIN));
        verify(historyRepository, never()).save(any());
    }

    @Test
    void terminalCancelledRejectsEverything() {
        DocumentParcel parcel = parcelIn(DeliveryStatus.CANCELLED);
        accessible(parcel, ADMIN);

        assertThrows(InvalidStatusTransitionException.class, () ->
                statusService.changeStatus(parcel.getId(), to(DeliveryStatus.PENDING), ADMIN));
        verify(historyRepository, never()).save(any());
    }

    @Test
    void assignedViaStatusEndpointIsRejected() {
        DocumentParcel parcel = parcelIn(DeliveryStatus.PENDING);
        accessible(parcel, ADMIN);

        // PENDING → ASSIGNED belongs to POST .../assign/{riderId} only.
        assertThrows(InvalidStatusTransitionException.class, () ->
                statusService.changeStatus(parcel.getId(), to(DeliveryStatus.ASSIGNED), ADMIN));
        assertEquals(DeliveryStatus.PENDING, parcel.getStatus());
    }

    @Test
    void progressionWithoutRiderIsRejected() {
        // Riderless ASSIGNED parcel: the lifecycle step is legal, but no
        // one carries it — reported as a missing-rider conflict.
        DocumentParcel parcel = parcelIn(DeliveryStatus.ASSIGNED);
        accessible(parcel, ADMIN);

        assertThrows(RiderRequiredException.class, () ->
                statusService.changeStatus(parcel.getId(), to(DeliveryStatus.PICKED_UP), ADMIN));
        verify(historyRepository, never()).save(any());
    }

    @Test
    void customerCannotChangeStatus() {
        DocumentParcel parcel = parcelIn(DeliveryStatus.ASSIGNED);

        assertThrows(AccessDeniedException.class, () ->
                statusService.changeStatus(parcel.getId(), to(DeliveryStatus.PICKED_UP), CUSTOMER));
        verify(parcelService, never()).findAccessibleParcel(any(), any());
    }

    @Test
    void changeOnUnknownParcelThrows404() {
        UUID id = UUID.randomUUID();
        when(parcelService.findAccessibleParcel(eq(id), eq(ADMIN)))
                .thenThrow(new ParcelNotFoundException("Parcel not found with id: " + id));

        assertThrows(ParcelNotFoundException.class, () ->
                statusService.changeStatus(id, to(DeliveryStatus.CANCELLED), ADMIN));
    }

    @Test
    void historyComesBackOldestFirst() {
        UUID parcelId = UUID.randomUUID();
        DocumentParcel parcel = parcelIn(DeliveryStatus.ASSIGNED);
        when(parcelService.findAccessibleParcel(eq(parcelId), eq(ADMIN))).thenReturn(parcel);
        ParcelStatusHistory first = new ParcelStatusHistory(parcel, DeliveryStatus.PENDING, "one");
        ParcelStatusHistory second = new ParcelStatusHistory(parcel, DeliveryStatus.ASSIGNED, "two");
        when(historyRepository.findByParcelIdOrderByChangedAtAscIdAsc(parcel.getId()))
                .thenReturn(List.of(first, second));

        var history = statusService.getHistory(parcelId, ADMIN);

        assertEquals(2, history.size());
        assertEquals(DeliveryStatus.PENDING, history.get(0).getStatus());
        assertEquals(DeliveryStatus.ASSIGNED, history.get(1).getStatus());
    }

    @Test
    void trackingReturnsParcelRiderAndHistory() {
        DocumentParcel parcel = parcelIn(DeliveryStatus.ASSIGNED);
        parcel.setTrackingId("CC-TRACK01");
        DispatchRider rider = new DispatchRider("Yaw Mensah", "0244123456");
        parcel.setRider(rider);
        when(parcelService.findAccessibleByTrackingId(eq("CC-TRACK01"), eq(ADMIN)))
                .thenReturn(parcel);
        ParcelStatusHistory pending =
                new ParcelStatusHistory(parcel, DeliveryStatus.PENDING, "Parcel registered");
        when(historyRepository.findByParcelIdOrderByChangedAtAscIdAsc(parcel.getId()))
                .thenReturn(List.of(pending));

        TrackingResponse tracking = statusService.trackByTrackingId("CC-TRACK01", ADMIN);

        assertEquals("CC-TRACK01", tracking.getParcel().getTrackingId());
        assertEquals(DeliveryStatus.ASSIGNED, tracking.getParcel().getStatus());
        assertTrue(tracking.getRider().getFullName().equals("Yaw Mensah"));
        assertEquals(1, tracking.getHistory().size());
        assertEquals(DeliveryStatus.PENDING, tracking.getHistory().get(0).getStatus());
    }

    @Test
    void rollbackSkipsParcelSaveWhenHistoryFails() {
        // Atomicity at service level: the parcel row must never be written
        // when the history insert fails. (@Transactional rolls back the
        // managed-entity change in production; the integration test proves
        // the same against a real database.)
        DocumentParcel parcel = parcelIn(DeliveryStatus.ASSIGNED);
        parcel.setRider(new DispatchRider("Yaw", "0200000001"));
        accessible(parcel, ADMIN);
        when(historyRepository.save(any())).thenThrow(new RuntimeException("history store down"));

        assertThrows(RuntimeException.class, () ->
                statusService.changeStatus(parcel.getId(), to(DeliveryStatus.PICKED_UP), ADMIN));
        verify(parcelRepository, never()).save(any());
    }
}
