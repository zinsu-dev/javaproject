package com.campuscourier.rider.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.campuscourier.common.exception.RiderHasActiveParcelsException;
import com.campuscourier.common.exception.RiderNotFoundException;
import com.campuscourier.parcel.dto.ParcelResponse;
import com.campuscourier.parcel.model.DocumentParcel;
import com.campuscourier.parcel.repository.ParcelRepository;
import com.campuscourier.rider.dto.CreateRiderRequest;
import com.campuscourier.rider.dto.RiderResponse;
import com.campuscourier.rider.dto.UpdateRiderRequest;
import com.campuscourier.rider.model.DispatchRider;
import com.campuscourier.rider.repository.DispatchRiderRepository;
import com.campuscourier.support.TestUsers;
import com.campuscourier.user.model.User;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * RiderService tests WITHOUT Spring or a database: both repositories
 * are Mockito fakes, so failures point at service logic.
 */
@ExtendWith(MockitoExtension.class)
class RiderServiceTest {

    @Mock
    private DispatchRiderRepository riderRepository;

    @Mock
    private ParcelRepository parcelRepository;

    private RiderService riderService;

    @BeforeEach
    void setUp() {
        riderService = new RiderService(riderRepository, parcelRepository);
    }

    private static CreateRiderRequest createRequest() {
        CreateRiderRequest request = new CreateRiderRequest();
        request.setFullName("Yaw Mensah");
        request.setPhoneNumber("0244123456");
        return request;
    }

    @Test
    void registerCreatesAvailableRider() {
        when(riderRepository.save(any(DispatchRider.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        RiderResponse response = riderService.register(createRequest());

        assertEquals("Yaw Mensah", response.getFullName());
        assertEquals("0244123456", response.getPhoneNumber());
        assertEquals(Boolean.TRUE, response.getAvailable());
        verify(riderRepository).save(any(DispatchRider.class));
    }

    @Test
    void findAllMapsEveryRider() {
        when(riderRepository.findAll()).thenReturn(List.of(
                new DispatchRider("Yaw Mensah", "0244123456"),
                new DispatchRider("Esi Owusu", "0200000001")));

        List<RiderResponse> all = riderService.findAll();

        assertEquals(2, all.size());
        assertEquals("Yaw Mensah", all.get(0).getFullName());
    }

    @Test
    void findByIdReturnsRider() {
        UUID id = UUID.randomUUID();
        when(riderRepository.findById(id))
                .thenReturn(Optional.of(new DispatchRider("Yaw Mensah", "0244123456")));

        RiderResponse response = riderService.findById(id);

        assertEquals("Yaw Mensah", response.getFullName());
    }

    @Test
    void findByIdThrows404WhenMissing() {
        UUID id = UUID.randomUUID();
        when(riderRepository.findById(id)).thenReturn(Optional.empty());

        assertThrows(RiderNotFoundException.class, () -> riderService.findById(id));
    }

    @Test
    void findAvailableReturnsOnlyFreeRiders() {
        when(riderRepository.findByAvailableTrue()).thenReturn(
                List.of(new DispatchRider("Free Rider", "0200000001")));

        List<RiderResponse> free = riderService.findAvailable();

        assertEquals(1, free.size());
        assertEquals("Free Rider", free.get(0).getFullName());
        assertEquals(Boolean.TRUE, free.get(0).getAvailable());
    }

    @Test
    void updateChangesEditableFields() {
        UUID id = UUID.randomUUID();
        when(riderRepository.findById(id))
                .thenReturn(Optional.of(new DispatchRider("Old Name", "0200000000")));

        UpdateRiderRequest request = new UpdateRiderRequest();
        request.setFullName("New Name");
        request.setPhoneNumber("0277777777");

        RiderResponse response = riderService.update(id, request);

        assertEquals("New Name", response.getFullName());
        assertEquals("0277777777", response.getPhoneNumber());
    }

    @Test
    void updateThrows404WhenMissing() {
        UUID id = UUID.randomUUID();
        when(riderRepository.findById(id)).thenReturn(Optional.empty());

        UpdateRiderRequest request = new UpdateRiderRequest();
        request.setFullName("New Name");
        request.setPhoneNumber("0277777777");

        assertThrows(RiderNotFoundException.class, () -> riderService.update(id, request));
    }

    @Test
    void deleteRemovesRiderWithNoParcels() {
        UUID id = UUID.randomUUID();
        DispatchRider rider = new DispatchRider("Yaw Mensah", "0244123456");
        when(riderRepository.findById(id)).thenReturn(Optional.of(rider));
        when(parcelRepository.existsByRiderIdAndStatusIn(eq(id), any())).thenReturn(false);
        when(parcelRepository.existsByRiderId(id)).thenReturn(false);

        riderService.delete(id);

        verify(riderRepository).delete(rider);
    }

    @Test
    void deleteRejectsRiderWithActiveParcels() {
        UUID id = UUID.randomUUID();
        DispatchRider rider = new DispatchRider("Yaw Mensah", "0244123456");
        when(riderRepository.findById(id)).thenReturn(Optional.of(rider));
        when(parcelRepository.existsByRiderIdAndStatusIn(eq(id), any())).thenReturn(true);

        assertThrows(RiderHasActiveParcelsException.class, () -> riderService.delete(id));
        verify(riderRepository, never()).delete(any());
    }

    @Test
    void deleteRejectsRiderWithOnlyHistory() {
        // Delivered history still references the rider via the FK: deleting
        // would orphan history rows, so refuse with a clear 409 instead.
        UUID id = UUID.randomUUID();
        DispatchRider rider = new DispatchRider("Yaw Mensah", "0244123456");
        when(riderRepository.findById(id)).thenReturn(Optional.of(rider));
        when(parcelRepository.existsByRiderIdAndStatusIn(eq(id), any())).thenReturn(false);
        when(parcelRepository.existsByRiderId(id)).thenReturn(true);

        assertThrows(RiderHasActiveParcelsException.class, () -> riderService.delete(id));
        verify(riderRepository, never()).delete(any());
    }

    @Test
    void deleteThrows404WhenMissing() {
        UUID id = UUID.randomUUID();
        when(riderRepository.findById(id)).thenReturn(Optional.empty());

        assertThrows(RiderNotFoundException.class, () -> riderService.delete(id));
        verify(riderRepository, never()).delete(any());
    }

    @Test
    void findParcelsByRiderReturnsParcelResponses() {
        UUID riderId = UUID.randomUUID();
        when(riderRepository.findById(riderId))
                .thenReturn(Optional.of(new DispatchRider("Yaw Mensah", "0244123456")));
        when(parcelRepository.findByRiderId(riderId)).thenReturn(List.of(
                new DocumentParcel("A", "B", "X", "Y", new BigDecimal("1"))));

        List<ParcelResponse> parcels = riderService.findParcelsByRider(riderId);

        assertEquals(1, parcels.size());
        assertTrue(parcels.get(0).getTrackingId().startsWith("CC-"));
    }

    @Test
    void findParcelsByUnknownRiderThrows404() {
        UUID riderId = UUID.randomUUID();
        when(riderRepository.findById(riderId)).thenReturn(Optional.empty());

        assertThrows(RiderNotFoundException.class,
                () -> riderService.findParcelsByRider(riderId));
        verify(parcelRepository, never()).findByRiderId(any());
    }

    @Test
    void findMyProfileReturnsLinkedRider() {
        User user = TestUsers.riderUser();
        DispatchRider rider = new DispatchRider("Yaw Mensah", "0244123456");
        when(riderRepository.findByUserId(user.getId())).thenReturn(Optional.of(rider));

        RiderResponse response = riderService.findMyProfile(user);

        assertEquals("Yaw Mensah", response.getFullName());
    }

    @Test
    void findMyProfileThrows404WhenUnlinked() {
        User user = TestUsers.riderUser();
        when(riderRepository.findByUserId(user.getId())).thenReturn(Optional.empty());

        assertThrows(RiderNotFoundException.class, () -> riderService.findMyProfile(user));
    }

    @Test
    void findMyParcelsReturnsAssignedParcels() {
        User user = TestUsers.riderUser();
        DispatchRider rider = new DispatchRider("Yaw Mensah", "0244123456");
        when(riderRepository.findByUserId(user.getId())).thenReturn(Optional.of(rider));
        // Rider id is null until persisted; the mock answers regardless.
        when(parcelRepository.findByRiderId(rider.getId())).thenReturn(List.of(
                new DocumentParcel("A", "B", "X", "Y", new BigDecimal("1"))));

        List<ParcelResponse> parcels = riderService.findMyParcels(user);

        assertEquals(1, parcels.size());
    }
}
