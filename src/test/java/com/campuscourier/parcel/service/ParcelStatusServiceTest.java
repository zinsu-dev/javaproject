package com.campuscourier.parcel.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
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
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * Transition-rule tests WITHOUT Spring or a database: repositories and
 * ParcelService are Mockito fakes. Every lifecycle edge is covered here;
 * the integration test then proves the same rules against real SQL.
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

    @BeforeEach
    void setUp() {
        statusService = new ParcelStatusService(parcelRepository, historyRepository, parcelService);
    }

    private static DocumentParcel parcelIn(DeliveryStatus status, boolean withRider) {
        DocumentParcel parcel =
                new DocumentParcel("A", "B", "X", "Y", new BigDecimal("1"));
        parcel.setStatus(status);
        if (withRider) {
            parcel.setRider(new DispatchRider("Yaw Mensah", "0244123456"));
        }
        return parcel;
    }

    private static UpdateParcelStatusRequest to(DeliveryStatus status) {
        UpdateParcelStatusRequest request = new UpdateParcelStatusRequest();
        request.setStatus(status);
        request.setDescription("test move");
        return request;
    }

    private void stubParcel(Parcel parcel) {
        when(parcelRepository.findById(parcel.getId())).thenReturn(Optional.of(parcel));
    }

    @Test
    void assignedToPickedUpSucceeds() {
        DocumentParcel parcel = parcelIn(DeliveryStatus.ASSIGNED, true);
        stubParcel(parcel);

        ParcelResponse response =
                statusService.changeStatus(parcel.getId(), to(DeliveryStatus.PICKED_UP));

        assertEquals(DeliveryStatus.PICKED_UP, response.getStatus());
        verify(historyRepository).save(any(ParcelStatusHistory.class));
        // Non-terminal: rider availability untouched.
        verify(parcelService, never()).refreshRiderAvailability(any());
    }

    @Test
    void pickedUpToInTransitSucceeds() {
        DocumentParcel parcel = parcelIn(DeliveryStatus.PICKED_UP, true);
        stubParcel(parcel);

        ParcelResponse response =
                statusService.changeStatus(parcel.getId(), to(DeliveryStatus.IN_TRANSIT));

        assertEquals(DeliveryStatus.IN_TRANSIT, response.getStatus());
    }

    @Test
    void inTransitToDeliveredSucceedsAndFreesRider() {
        DocumentParcel parcel = parcelIn(DeliveryStatus.IN_TRANSIT, true);
        UUID riderId = parcel.getRider().getId();
        stubParcel(parcel);

        ParcelResponse response =
                statusService.changeStatus(parcel.getId(), to(DeliveryStatus.DELIVERED));

        assertEquals(DeliveryStatus.DELIVERED, response.getStatus());
        ArgumentCaptor<ParcelStatusHistory> history =
                ArgumentCaptor.forClass(ParcelStatusHistory.class);
        verify(historyRepository).save(history.capture());
        assertEquals(DeliveryStatus.DELIVERED, history.getValue().getStatus());
        assertEquals("test move", history.getValue().getDescription());
        verify(parcelService).refreshRiderAvailability(riderId);
    }

    @Test
    void cancelFromPendingSucceedsWithoutRider() {
        DocumentParcel parcel = parcelIn(DeliveryStatus.PENDING, false);
        stubParcel(parcel);

        ParcelResponse response =
                statusService.changeStatus(parcel.getId(), to(DeliveryStatus.CANCELLED));

        assertEquals(DeliveryStatus.CANCELLED, response.getStatus());
        verify(parcelService, never()).refreshRiderAvailability(any());
    }

    @Test
    void cancelFromAssignedSucceedsAndFreesRider() {
        DocumentParcel parcel = parcelIn(DeliveryStatus.ASSIGNED, true);
        stubParcel(parcel);

        ParcelResponse response =
                statusService.changeStatus(parcel.getId(), to(DeliveryStatus.CANCELLED));

        assertEquals(DeliveryStatus.CANCELLED, response.getStatus());
        verify(parcelService).refreshRiderAvailability(parcel.getRider().getId());
    }

    @Test
    void cancelFromPickedUpSucceeds() {
        // NOTE: unsaved parcels have null ids, so each test stubs exactly
        // ONE parcel — stubbing two would collide on findById(null).
        DocumentParcel pickedUp = parcelIn(DeliveryStatus.PICKED_UP, true);
        when(parcelRepository.findById(pickedUp.getId())).thenReturn(Optional.of(pickedUp));

        assertEquals(DeliveryStatus.CANCELLED, statusService
                .changeStatus(pickedUp.getId(), to(DeliveryStatus.CANCELLED)).getStatus());
    }

    @Test
    void cancelFromInTransitSucceeds() {
        DocumentParcel inTransit = parcelIn(DeliveryStatus.IN_TRANSIT, true);
        when(parcelRepository.findById(inTransit.getId())).thenReturn(Optional.of(inTransit));

        assertEquals(DeliveryStatus.CANCELLED, statusService
                .changeStatus(inTransit.getId(), to(DeliveryStatus.CANCELLED)).getStatus());
    }

    @Test
    void skipStepIsRejected() {
        DocumentParcel parcel = parcelIn(DeliveryStatus.PENDING, false);
        stubParcel(parcel);

        assertThrows(InvalidStatusTransitionException.class, () ->
                statusService.changeStatus(parcel.getId(), to(DeliveryStatus.IN_TRANSIT)));
        verify(historyRepository, never()).save(any());
    }

    @Test
    void backwardsMoveIsRejected() {
        DocumentParcel parcel = parcelIn(DeliveryStatus.IN_TRANSIT, true);
        stubParcel(parcel);

        assertThrows(InvalidStatusTransitionException.class, () ->
                statusService.changeStatus(parcel.getId(), to(DeliveryStatus.PICKED_UP)));
    }

    @Test
    void sameStatusIsRejected() {
        DocumentParcel parcel = parcelIn(DeliveryStatus.ASSIGNED, true);
        stubParcel(parcel);

        assertThrows(InvalidStatusTransitionException.class, () ->
                statusService.changeStatus(parcel.getId(), to(DeliveryStatus.ASSIGNED)));
    }

    @Test
    void terminalDeliveredRejectsEverything() {
        DocumentParcel delivered = parcelIn(DeliveryStatus.DELIVERED, true);
        when(parcelRepository.findById(delivered.getId())).thenReturn(Optional.of(delivered));

        assertThrows(InvalidStatusTransitionException.class, () ->
                statusService.changeStatus(delivered.getId(), to(DeliveryStatus.IN_TRANSIT)));
        verify(historyRepository, never()).save(any());
    }

    @Test
    void terminalCancelledRejectsEverything() {
        DocumentParcel cancelled = parcelIn(DeliveryStatus.CANCELLED, false);
        when(parcelRepository.findById(cancelled.getId())).thenReturn(Optional.of(cancelled));

        assertThrows(InvalidStatusTransitionException.class, () ->
                statusService.changeStatus(cancelled.getId(), to(DeliveryStatus.PENDING)));
        verify(historyRepository, never()).save(any());
    }

    @Test
    void assignedViaStatusEndpointIsRejected() {
        DocumentParcel parcel = parcelIn(DeliveryStatus.PENDING, false);
        stubParcel(parcel);

        // PENDING → ASSIGNED belongs to POST .../assign/{riderId} only.
        assertThrows(InvalidStatusTransitionException.class, () ->
                statusService.changeStatus(parcel.getId(), to(DeliveryStatus.ASSIGNED)));
        assertEquals(DeliveryStatus.PENDING, parcel.getStatus());
    }

    @Test
    void progressionWithoutRiderIsRejected() {
        DocumentParcel parcel = parcelIn(DeliveryStatus.ASSIGNED, false);
        stubParcel(parcel);
        // Rider removed after assignment (or never linked): delivery
        // steps are impossible without someone carrying the parcel.
        parcel.setRider(null);

        assertThrows(RiderRequiredException.class, () ->
                statusService.changeStatus(parcel.getId(), to(DeliveryStatus.PICKED_UP)));
        verify(historyRepository, never()).save(any());
    }

    @Test
    void changeOnUnknownParcelThrows404() {
        UUID id = UUID.randomUUID();
        when(parcelRepository.findById(id)).thenReturn(Optional.empty());

        assertThrows(ParcelNotFoundException.class, () ->
                statusService.changeStatus(id, to(DeliveryStatus.CANCELLED)));
    }

    @Test
    void historyComesBackOldestFirst() {
        UUID parcelId = UUID.randomUUID();
        when(parcelRepository.existsById(parcelId)).thenReturn(true);
        ParcelStatusHistory first = new ParcelStatusHistory(null, DeliveryStatus.PENDING, "one");
        ParcelStatusHistory second = new ParcelStatusHistory(null, DeliveryStatus.ASSIGNED, "two");
        when(historyRepository.findByParcelIdOrderByChangedAtAscIdAsc(parcelId))
                .thenReturn(List.of(first, second));

        var history = statusService.getHistory(parcelId);

        assertEquals(2, history.size());
        assertEquals(DeliveryStatus.PENDING, history.get(0).getStatus());
        assertEquals(DeliveryStatus.ASSIGNED, history.get(1).getStatus());
    }

    @Test
    void trackingReturnsParcelRiderAndHistory() {
        DocumentParcel parcel = parcelIn(DeliveryStatus.ASSIGNED, true);
        parcel.setTrackingId("CC-TRACK01");
        when(parcelRepository.findByTrackingId("CC-TRACK01"))
                .thenReturn(Optional.of(parcel));
        ParcelStatusHistory pending =
                new ParcelStatusHistory(parcel, DeliveryStatus.PENDING, "Parcel registered");
        when(historyRepository.findByParcelIdOrderByChangedAtAscIdAsc(parcel.getId()))
                .thenReturn(List.of(pending));

        TrackingResponse tracking = statusService.trackByTrackingId("CC-TRACK01");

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
        DocumentParcel parcel = parcelIn(DeliveryStatus.ASSIGNED, true);
        stubParcel(parcel);
        when(historyRepository.save(any())).thenThrow(new RuntimeException("history store down"));

        assertThrows(RuntimeException.class, () ->
                statusService.changeStatus(parcel.getId(), to(DeliveryStatus.PICKED_UP)));
        verify(parcelRepository, never()).save(any());
    }
}
