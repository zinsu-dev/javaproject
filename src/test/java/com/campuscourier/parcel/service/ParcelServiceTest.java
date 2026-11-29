package com.campuscourier.parcel.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.campuscourier.common.exception.DuplicateTrackingIdException;
import com.campuscourier.common.exception.ParcelAlreadyAssignedException;
import com.campuscourier.common.exception.ParcelNotFoundException;
import com.campuscourier.common.exception.RiderNotFoundException;
import com.campuscourier.common.exception.RiderUnavailableException;
import com.campuscourier.parcel.dto.CreateParcelRequest;
import com.campuscourier.parcel.dto.ParcelResponse;
import com.campuscourier.parcel.dto.UpdateParcelRequest;
import com.campuscourier.parcel.factory.ParcelFactory;
import com.campuscourier.parcel.model.BulkFreight;
import com.campuscourier.parcel.model.DeliveryStatus;
import com.campuscourier.parcel.model.DocumentParcel;
import com.campuscourier.parcel.model.FragileParcel;
import com.campuscourier.parcel.model.ParcelStatusHistory;
import com.campuscourier.parcel.model.ParcelType;
import com.campuscourier.parcel.repository.ParcelRepository;
import com.campuscourier.parcel.repository.ParcelStatusHistoryRepository;
import com.campuscourier.rider.model.DispatchRider;
import com.campuscourier.rider.repository.DispatchRiderRepository;
import com.campuscourier.support.TestUsers;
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
 * Service tests WITHOUT Spring or a database: ParcelRepository and
 * ParcelFactory are Mockito fakes, so failures point at service logic.
 * Uses the REAL factory (not a mock) so the correct-subclass wiring
 * is genuinely exercised.
 */
@ExtendWith(MockitoExtension.class)
class ParcelServiceTest {

    @Mock
    private ParcelRepository parcelRepository;

    @Mock
    private DispatchRiderRepository riderRepository;

    @Mock
    private ParcelStatusHistoryRepository historyRepository;

    private ParcelService parcelService;

    // Real factory (not a mock): the correct-subclass wiring is genuinely
    // exercised, while the database stays faked.
    @BeforeEach
    void setUp() {
        parcelService = new ParcelService(
                parcelRepository, riderRepository, historyRepository, new ParcelFactory());
    }

    private static CreateParcelRequest createRequest(ParcelType type) {
        CreateParcelRequest request = new CreateParcelRequest();
        request.setParcelType(type);
        request.setSenderName("Ama");
        request.setRecipientName("Kofi");
        request.setPickupLocation("Hall A");
        request.setDestination("Library");
        request.setWeight(new BigDecimal("2.000"));
        return request;
    }

    private static UpdateParcelRequest updateRequest() {
        UpdateParcelRequest request = new UpdateParcelRequest();
        request.setSenderName("Yaw");
        request.setRecipientName("Esi");
        request.setPickupLocation("Gate");
        request.setDestination("Faculty");
        request.setWeight(new BigDecimal("3.000"));
        return request;
    }

    @Test
    void createDocumentParcelPersistsAndReturnsFees() {
        when(parcelRepository.existsByTrackingId(any())).thenReturn(false);
        when(parcelRepository.save(any(DocumentParcel.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ParcelResponse response = parcelService.create(createRequest(ParcelType.DOCUMENT), TestUsers.customer());

        assertEquals(ParcelType.DOCUMENT, response.getParcelType());
        assertEquals(DeliveryStatus.PENDING, response.getStatus());
        assertTrue(new BigDecimal("500").compareTo(response.getHandlingFee()) == 0);
        assertTrue(new BigDecimal("500").compareTo(response.getTotalFee()) == 0);
        assertTrue(response.getTrackingId().startsWith("CC-"));
        ArgumentCaptor<DocumentParcel> saved =
                ArgumentCaptor.forClass(DocumentParcel.class);
        verify(parcelRepository).save(saved.capture());
        assertEquals("customer@test.local", saved.getValue().getOwner().getEmail());

        // Same transaction also writes the initial PENDING trail entry.
        ArgumentCaptor<ParcelStatusHistory> history =
                ArgumentCaptor.forClass(ParcelStatusHistory.class);
        verify(historyRepository).save(history.capture());
        assertEquals(DeliveryStatus.PENDING, history.getValue().getStatus());
    }

    @Test
    void createFragileParcelUsesFragileFee() {
        when(parcelRepository.existsByTrackingId(any())).thenReturn(false);
        when(parcelRepository.save(any(FragileParcel.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ParcelResponse response = parcelService.create(createRequest(ParcelType.FRAGILE), TestUsers.customer());

        assertEquals(ParcelType.FRAGILE, response.getParcelType());
        assertTrue(new BigDecimal("1500").compareTo(response.getHandlingFee()) == 0);
    }

    @Test
    void createBulkFreightUsesBulkFee() {
        when(parcelRepository.existsByTrackingId(any())).thenReturn(false);
        when(parcelRepository.save(any(BulkFreight.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ParcelResponse response = parcelService.create(createRequest(ParcelType.BULK), TestUsers.customer());

        assertEquals(ParcelType.BULK, response.getParcelType());
        assertTrue(new BigDecimal("3000").compareTo(response.getHandlingFee()) == 0);
    }

    @Test
    void createRejectsDuplicateTrackingId() {
        when(parcelRepository.existsByTrackingId(any())).thenReturn(true);

        assertThrows(DuplicateTrackingIdException.class,
                () -> parcelService.create(createRequest(ParcelType.DOCUMENT), TestUsers.customer()));
        verify(parcelRepository, never()).save(any());
    }

    @Test
    void failedCreationLeavesNoRecordBehind() {
        // Validation lives in the entity constructor, which runs BEFORE
        // any repository call: an illegal weight fails fast and nothing
        // (parcel or history row) is ever written.
        CreateParcelRequest bad = createRequest(ParcelType.DOCUMENT);
        bad.setWeight(BigDecimal.ZERO);

        assertThrows(IllegalArgumentException.class,
                () -> parcelService.create(bad, TestUsers.customer()));
        verify(parcelRepository, never()).save(any());
        verify(historyRepository, never()).save(any());
    }

    @Test
    void findAllMapsEveryParcel() {
        DocumentParcel first = new DocumentParcel("A", "B", "X", "Y", new BigDecimal("1"));
        FragileParcel second = new FragileParcel("A", "B", "X", "Y", new BigDecimal("1"));
        when(parcelRepository.findAll()).thenReturn(List.of(first, second));

        List<ParcelResponse> all = parcelService.findAll();

        assertEquals(2, all.size());
        assertEquals(ParcelType.DOCUMENT, all.get(0).getParcelType());
        assertEquals(ParcelType.FRAGILE, all.get(1).getParcelType());
    }

    @Test
    void findByIdReturnsOwnParcel() {
        UUID id = UUID.randomUUID();
        DocumentParcel parcel =
                new DocumentParcel("A", "B", "X", "Y", new BigDecimal("1"));
        parcel.setOwner(TestUsers.customer());
        when(parcelRepository.findById(id)).thenReturn(Optional.of(parcel));

        ParcelResponse response = parcelService.findById(id, TestUsers.customer());

        assertEquals(ParcelType.DOCUMENT, response.getParcelType());
    }

    @Test
    void findByIdThrows404WhenMissing() {
        UUID id = UUID.randomUUID();
        when(parcelRepository.findById(id)).thenReturn(Optional.empty());

        assertThrows(ParcelNotFoundException.class, () -> parcelService.findById(id, TestUsers.customer()));
    }

    @Test
    void adminCanViewAnotherCustomersParcel() {
        UUID id = UUID.randomUUID();
        DocumentParcel parcel =
                new DocumentParcel("A", "B", "X", "Y", new BigDecimal("1"));
        parcel.setOwner(TestUsers.customer());
        when(parcelRepository.findById(id)).thenReturn(Optional.of(parcel));

        ParcelResponse response = parcelService.findById(id, TestUsers.admin());

        assertEquals(ParcelType.DOCUMENT, response.getParcelType());
    }

    @Test
    void customerCannotViewAnotherCustomersParcel() {
        // Same lookup, different customer → 404 (not 403): the response
        // must not reveal whether the parcel exists.
        UUID id = UUID.randomUUID();
        DocumentParcel parcel =
                new DocumentParcel("A", "B", "X", "Y", new BigDecimal("1"));
        parcel.setOwner(TestUsers.customer());
        when(parcelRepository.findById(id)).thenReturn(Optional.of(parcel));

        assertThrows(ParcelNotFoundException.class,
                () -> parcelService.findById(id, TestUsers.otherCustomer()));
    }

    @Test
    void assignedRiderCanViewParcel() {
        UUID id = UUID.randomUUID();
        DocumentParcel parcel =
                new DocumentParcel("A", "B", "X", "Y", new BigDecimal("1"));
        parcel.setOwner(TestUsers.customer());
        DispatchRider rider = new DispatchRider("Yaw Mensah", "0244123456");
        rider.setUser(TestUsers.riderUser());
        parcel.setRider(rider);
        when(parcelRepository.findById(id)).thenReturn(Optional.of(parcel));

        ParcelResponse response = parcelService.findById(id, TestUsers.riderUser());

        assertEquals(ParcelType.DOCUMENT, response.getParcelType());
    }

    @Test
    void updateChangesEditableFields() {
        UUID id = UUID.randomUUID();
        DocumentParcel parcel =
                new DocumentParcel("Old", "Old", "Old", "Old", new BigDecimal("1"));
        when(parcelRepository.findById(id)).thenReturn(Optional.of(parcel));

        ParcelResponse response = parcelService.update(id, updateRequest());

        assertEquals("Yaw", response.getSenderName());
        assertEquals("Esi", response.getRecipientName());
        assertEquals("Gate", response.getPickupLocation());
        assertEquals("Faculty", response.getDestination());
        assertTrue(new BigDecimal("3.000").compareTo(response.getWeight()) == 0);
    }

    @Test
    void updateThrows404WhenMissing() {
        UUID id = UUID.randomUUID();
        when(parcelRepository.findById(id)).thenReturn(Optional.empty());

        assertThrows(ParcelNotFoundException.class,
                () -> parcelService.update(id, updateRequest()));
    }

    @Test
    void deleteRemovesExistingParcel() {
        UUID id = UUID.randomUUID();
        DocumentParcel parcel =
                new DocumentParcel("A", "B", "X", "Y", new BigDecimal("1"));
        when(parcelRepository.findById(id)).thenReturn(Optional.of(parcel));

        parcelService.delete(id);

        // Trail rows are removed first (FK), then the parcel itself.
        verify(historyRepository).deleteByParcelId(id);
        verify(parcelRepository).delete(parcel);
    }

    @Test
    void deleteThrows404WhenMissing() {
        UUID id = UUID.randomUUID();
        when(parcelRepository.findById(id)).thenReturn(Optional.empty());

        assertThrows(ParcelNotFoundException.class, () -> parcelService.delete(id));
        verify(parcelRepository, never()).delete(any());
    }

    // ---------- assignment ----------

    private static DispatchRider availableRider() {
        return new DispatchRider("Yaw Mensah", "0244123456");
    }

    @Test
    void assignLinksRiderMarksAssignedAndBusiesRider() {
        UUID parcelId = UUID.randomUUID();
        UUID riderId = UUID.randomUUID();
        DocumentParcel parcel =
                new DocumentParcel("A", "B", "X", "Y", new BigDecimal("1"));
        DispatchRider rider = availableRider();
        when(parcelRepository.findById(parcelId)).thenReturn(Optional.of(parcel));
        when(riderRepository.findById(riderId)).thenReturn(Optional.of(rider));
        when(parcelRepository.existsByRiderIdAndStatusIn(eq(riderId), any()))
                .thenReturn(false);

        ParcelResponse response = parcelService.assignRider(parcelId, riderId);

        assertEquals(DeliveryStatus.ASSIGNED, response.getStatus());
        assertEquals(DeliveryStatus.ASSIGNED, parcel.getStatus());
        assertEquals(rider, parcel.getRider());
        assertEquals(Boolean.FALSE, rider.isAvailable());
        verify(parcelRepository).save(parcel);
        verify(riderRepository).save(rider);

        // Exactly one ASSIGNED trail entry for the single status change.
        ArgumentCaptor<ParcelStatusHistory> history =
                ArgumentCaptor.forClass(ParcelStatusHistory.class);
        verify(historyRepository).save(history.capture());
        assertEquals(DeliveryStatus.ASSIGNED, history.getValue().getStatus());
    }

    @Test
    void assignRejectsUnavailableRider() {
        UUID parcelId = UUID.randomUUID();
        UUID riderId = UUID.randomUUID();
        DocumentParcel parcel =
                new DocumentParcel("A", "B", "X", "Y", new BigDecimal("1"));
        DispatchRider busy = availableRider();
        busy.setAvailable(Boolean.FALSE);
        when(parcelRepository.findById(parcelId)).thenReturn(Optional.of(parcel));
        when(riderRepository.findById(riderId)).thenReturn(Optional.of(busy));

        assertThrows(RiderUnavailableException.class,
                () -> parcelService.assignRider(parcelId, riderId));
        // Nothing written: parcel untouched, still PENDING and riderless.
        assertEquals(DeliveryStatus.PENDING, parcel.getStatus());
        assertNull(parcel.getRider());
        verify(parcelRepository, never()).save(any());
    }

    @Test
    void assignRejectsMissingParcel() {
        UUID parcelId = UUID.randomUUID();
        UUID riderId = UUID.randomUUID();
        when(parcelRepository.findById(parcelId)).thenReturn(Optional.empty());

        assertThrows(ParcelNotFoundException.class,
                () -> parcelService.assignRider(parcelId, riderId));
        verify(riderRepository, never()).findById(any());
    }

    @Test
    void assignRejectsMissingRider() {
        UUID parcelId = UUID.randomUUID();
        UUID riderId = UUID.randomUUID();
        DocumentParcel parcel =
                new DocumentParcel("A", "B", "X", "Y", new BigDecimal("1"));
        when(parcelRepository.findById(parcelId)).thenReturn(Optional.of(parcel));
        when(riderRepository.findById(riderId)).thenReturn(Optional.empty());

        assertThrows(RiderNotFoundException.class,
                () -> parcelService.assignRider(parcelId, riderId));
        assertEquals(DeliveryStatus.PENDING, parcel.getStatus());
    }

    @Test
    void assignRejectsAlreadyAssignedParcel() {
        UUID parcelId = UUID.randomUUID();
        UUID riderId = UUID.randomUUID();
        DocumentParcel parcel =
                new DocumentParcel("A", "B", "X", "Y", new BigDecimal("1"));
        parcel.setStatus(DeliveryStatus.ASSIGNED);
        when(parcelRepository.findById(parcelId)).thenReturn(Optional.of(parcel));
        when(riderRepository.findById(riderId)).thenReturn(Optional.of(availableRider()));

        assertThrows(ParcelAlreadyAssignedException.class,
                () -> parcelService.assignRider(parcelId, riderId));
        verify(parcelRepository, never()).save(any());
        verify(riderRepository, never()).save(any());
    }

    @Test
    void refreshFreesRiderWithOnlyTerminalParcels() {
        UUID riderId = UUID.randomUUID();
        DispatchRider rider = availableRider();
        rider.setAvailable(Boolean.FALSE);
        when(riderRepository.findById(riderId)).thenReturn(Optional.of(rider));
        when(parcelRepository.existsByRiderIdAndStatusIn(eq(riderId), any()))
                .thenReturn(false);

        parcelService.refreshRiderAvailability(riderId);

        assertEquals(Boolean.TRUE, rider.isAvailable());
    }

    @Test
    void refreshKeepsRiderBusyWithActiveParcel() {
        UUID riderId = UUID.randomUUID();
        DispatchRider rider = availableRider();
        when(riderRepository.findById(riderId)).thenReturn(Optional.of(rider));
        when(parcelRepository.existsByRiderIdAndStatusIn(eq(riderId), any()))
                .thenReturn(true);

        parcelService.refreshRiderAvailability(riderId);

        assertEquals(Boolean.FALSE, rider.isAvailable());
    }
}
