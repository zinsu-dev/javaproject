package com.campuscourier.parcel.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.campuscourier.common.exception.InvalidStatusTransitionException;
import com.campuscourier.common.exception.ParcelAlreadyAssignedException;
import com.campuscourier.common.exception.ParcelNotFoundException;
import com.campuscourier.common.exception.RiderNotFoundException;
import com.campuscourier.common.exception.RiderUnavailableException;
import com.campuscourier.parcel.dto.ParcelResponse;
import com.campuscourier.parcel.dto.StatusHistoryResponse;
import com.campuscourier.parcel.dto.TrackingResponse;
import com.campuscourier.parcel.model.DeliveryStatus;
import com.campuscourier.parcel.model.DocumentParcel;
import com.campuscourier.parcel.model.ParcelStatusHistory;
import com.campuscourier.parcel.service.ParcelService;
import com.campuscourier.parcel.service.ParcelStatusService;
import com.campuscourier.support.ControllerSliceBase;
import com.campuscourier.support.TestUsers;
import com.campuscourier.user.model.User;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MvcResult;

/**
 * HTTP tests for ParcelController WITHOUT a database or server.
 * Security filters stay ON: @WithMockUser plays each role (absent user
 * proves 401s), service fakes prove the HTTP contract.
 */
@WebMvcTest(ParcelController.class)
class ParcelControllerTest extends ControllerSliceBase {

    @MockitoBean
    private ParcelService parcelService;

    @MockitoBean
    private ParcelStatusService statusService;

    private static final User CUSTOMER = TestUsers.customer();
    private static final User ADMIN = TestUsers.admin();

    private static DocumentParcel document() {
        return new DocumentParcel("Ama", "Kofi", "Hall A", "Library", new BigDecimal("2.000"));
    }

    private static String validCreateJson() {
        return """
                {
                  "parcelType": "DOCUMENT",
                  "senderName": "Ama",
                  "recipientName": "Kofi",
                  "pickupLocation": "Hall A",
                  "destination": "Library",
                  "weight": 2.0
                }
                """;
    }

    private void asCustomer() {
        when(authService.requireUser()).thenReturn(CUSTOMER);
        when(authService.isAdmin(any())).thenReturn(false);
    }

    private void asAdmin() {
        when(authService.requireUser()).thenReturn(ADMIN);
        when(authService.isAdmin(any())).thenReturn(true);
    }

    // ---------- create ----------

    @Test
    @WithMockUser(username = "customer@test.local", roles = "CUSTOMER")
    void customerCanCreateParcel() throws Exception {
        asCustomer();
        ParcelResponse response = ParcelResponse.from(document());
        when(parcelService.create(any(), eq(CUSTOMER))).thenReturn(response);

        mockMvc.perform(post("/api/parcels")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validCreateJson()))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.parcelType").value("DOCUMENT"))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.handlingFee").value(500))
                .andExpect(jsonPath("$.totalFee").value(500));
    }

    @Test
    @WithMockUser(roles = "RIDER")
    void riderCannotCreateParcel() throws Exception {
        mockMvc.perform(post("/api/parcels")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validCreateJson()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    void unauthenticatedCreateIsRejected() throws Exception {
        mockMvc.perform(post("/api/parcels")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validCreateJson()))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    @WithMockUser(roles = "CUSTOMER")
    void postBlankSenderReturns400WithErrorShape() throws Exception {
        asCustomer();
        String invalid = validCreateJson().replace("\"senderName\": \"Ama\"", "\"senderName\": \"\"");

        mockMvc.perform(post("/api/parcels")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalid))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message").exists())
                .andExpect(jsonPath("$.path").value("/api/parcels"))
                .andExpect(jsonPath("$.timestamp").exists());
    }

    @Test
    @WithMockUser(roles = "CUSTOMER")
    void postUnknownParcelTypeReturns400() throws Exception {
        asCustomer();
        String invalid = validCreateJson().replace("DOCUMENT", "EXPRESS");

        mockMvc.perform(post("/api/parcels")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalid))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    // ---------- list / get (role-scoped) ----------

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminListsAllParcels() throws Exception {
        asAdmin();
        when(parcelService.findAll())
                .thenReturn(List.of(ParcelResponse.from(document())));

        mockMvc.perform(get("/api/parcels"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$[0].parcelType").value("DOCUMENT"));

        verify(parcelService).findAll();
    }

    @Test
    @WithMockUser(username = "customer@test.local", roles = "CUSTOMER")
    void customerListsOnlyOwnParcels() throws Exception {
        asCustomer();
        when(parcelService.findByOwner(CUSTOMER))
                .thenReturn(List.of(ParcelResponse.from(document())));

        mockMvc.perform(get("/api/parcels"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());

        verify(parcelService).findByOwner(CUSTOMER);
    }

    @Test
    @WithMockUser(roles = "RIDER")
    void riderCannotListParcels() throws Exception {
        mockMvc.perform(get("/api/parcels"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    void unauthenticatedListIsRejected() throws Exception {
        mockMvc.perform(get("/api/parcels"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(roles = "CUSTOMER")
    void getByIdReturns200() throws Exception {
        asCustomer();
        ParcelResponse response = ParcelResponse.from(document());
        UUID id = UUID.randomUUID();
        when(parcelService.findById(eq(id), eq(CUSTOMER))).thenReturn(response);

        mockMvc.perform(get("/api/parcels/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.trackingId").value(response.getTrackingId()));
    }

    @Test
    @WithMockUser(roles = "CUSTOMER")
    void getByUnknownIdReturns404() throws Exception {
        asCustomer();
        UUID id = UUID.randomUUID();
        when(parcelService.findById(eq(id), eq(CUSTOMER)))
                .thenThrow(new ParcelNotFoundException("Parcel not found with id: " + id));

        mockMvc.perform(get("/api/parcels/{id}", id))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"));
    }

    // ---------- tracking ----------

    @Test
    @WithMockUser(roles = "CUSTOMER")
    void trackByTrackingIdReturns200() throws Exception {
        asCustomer();
        DocumentParcel parcel =
                new DocumentParcel("A", "B", "X", "Y", new BigDecimal("1"));
        TrackingResponse tracking = TrackingResponse.from(parcel, List.of());
        when(statusService.trackByTrackingId(eq("CC-ABC123"), eq(CUSTOMER)))
                .thenReturn(tracking);

        mockMvc.perform(get("/api/parcels/track/{trackingId}", "CC-ABC123"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.parcel.trackingId").value(parcel.getTrackingId()))
                .andExpect(jsonPath("$.parcel.status").value("PENDING"))
                .andExpect(jsonPath("$.rider").doesNotExist())
                .andExpect(jsonPath("$.history").isArray());
    }

    @Test
    @WithMockUser(roles = "CUSTOMER")
    void trackUnknownCodeReturns404() throws Exception {
        asCustomer();
        when(statusService.trackByTrackingId(eq("CC-NOPE"), eq(CUSTOMER)))
                .thenThrow(new ParcelNotFoundException("Parcel not found with tracking ID: CC-NOPE"));

        mockMvc.perform(get("/api/parcels/track/{trackingId}", "CC-NOPE"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    // ---------- update / delete / assign (ADMIN only) ----------

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminCanUpdateParcel() throws Exception {
        ParcelResponse response = ParcelResponse.from(document());
        UUID id = UUID.randomUUID();
        when(parcelService.update(eq(id), any())).thenReturn(response);

        String updateJson = """
                {
                  "senderName": "Yaw",
                  "recipientName": "Esi",
                  "pickupLocation": "Gate",
                  "destination": "Faculty",
                  "weight": 3.0
                }
                """;

        mockMvc.perform(put("/api/parcels/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.trackingId").value(response.getTrackingId()));
    }

    @Test
    @WithMockUser(roles = "CUSTOMER")
    void customerCannotUpdateParcel() throws Exception {
        mockMvc.perform(put("/api/parcels/{id}", UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"senderName":"A","recipientName":"B","pickupLocation":"X",
                                 "destination":"Y","weight":1}"""))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void deleteExistingReturns204() throws Exception {
        UUID id = UUID.randomUUID();

        mockMvc.perform(delete("/api/parcels/{id}", id))
                .andExpect(status().isNoContent());

        verify(parcelService).delete(id);
    }

    @Test
    @WithMockUser(roles = "CUSTOMER")
    void customerCannotDeleteParcel() throws Exception {
        mockMvc.perform(delete("/api/parcels/{id}", UUID.randomUUID()))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void assignRiderReturns200WithAssignedStatus() throws Exception {
        UUID parcelId = UUID.randomUUID();
        UUID riderId = UUID.randomUUID();
        DocumentParcel assigned =
                new DocumentParcel("A", "B", "X", "Y", new BigDecimal("1"));
        assigned.setStatus(DeliveryStatus.ASSIGNED);
        ParcelResponse response = ParcelResponse.from(assigned);
        when(parcelService.assignRider(eq(parcelId), eq(riderId))).thenReturn(response);

        mockMvc.perform(post("/api/parcels/{parcelId}/assign/{riderId}", parcelId, riderId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ASSIGNED"))
                .andExpect(jsonPath("$.trackingId").value(response.getTrackingId()));
    }

    @Test
    @WithMockUser(roles = "CUSTOMER")
    void customerCannotAssignRider() throws Exception {
        mockMvc.perform(post("/api/parcels/{parcelId}/assign/{riderId}",
                        UUID.randomUUID(), UUID.randomUUID()))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void assignUnavailableRiderReturns409() throws Exception {
        UUID parcelId = UUID.randomUUID();
        UUID riderId = UUID.randomUUID();
        when(parcelService.assignRider(eq(parcelId), eq(riderId)))
                .thenThrow(new RiderUnavailableException("Rider is currently unavailable: " + riderId));

        mockMvc.perform(post("/api/parcels/{parcelId}/assign/{riderId}", parcelId, riderId))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.error").value("Conflict"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void assignAlreadyAssignedParcelReturns409() throws Exception {
        UUID parcelId = UUID.randomUUID();
        UUID riderId = UUID.randomUUID();
        when(parcelService.assignRider(eq(parcelId), eq(riderId)))
                .thenThrow(new ParcelAlreadyAssignedException("Parcel is already ASSIGNED."));

        mockMvc.perform(post("/api/parcels/{parcelId}/assign/{riderId}", parcelId, riderId))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void assignMissingRiderReturns404() throws Exception {
        UUID parcelId = UUID.randomUUID();
        UUID riderId = UUID.randomUUID();
        when(parcelService.assignRider(eq(parcelId), eq(riderId)))
                .thenThrow(new RiderNotFoundException("Rider not found with id: " + riderId));

        mockMvc.perform(post("/api/parcels/{parcelId}/assign/{riderId}", parcelId, riderId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    // ---------- status + history ----------

    @Test
    @WithMockUser(roles = "RIDER")
    void riderCanAdvanceOwnParcel() throws Exception {
        User rider = TestUsers.riderUser();
        when(authService.requireUser()).thenReturn(rider);
        UUID id = UUID.randomUUID();
        DocumentParcel pickedUp =
                new DocumentParcel("A", "B", "X", "Y", new BigDecimal("1"));
        pickedUp.setStatus(DeliveryStatus.PICKED_UP);
        when(statusService.changeStatus(eq(id), any(), eq(rider)))
                .thenReturn(ParcelResponse.from(pickedUp));

        mockMvc.perform(patch("/api/parcels/{id}/status", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status": "PICKED_UP", "description": "Collected"}"""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PICKED_UP"));
    }

    @Test
    @WithMockUser(roles = "CUSTOMER")
    void customerCannotChangeStatus() throws Exception {
        mockMvc.perform(patch("/api/parcels/{id}/status", UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status": "CANCELLED"}"""))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void patchInvalidTransitionReturns409() throws Exception {
        asAdmin();
        UUID id = UUID.randomUUID();
        when(statusService.changeStatus(eq(id), any(), eq(ADMIN)))
                .thenThrow(new InvalidStatusTransitionException(
                        "Cannot change parcel status from PENDING to IN_TRANSIT."));

        mockMvc.perform(patch("/api/parcels/{id}/status", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status": "IN_TRANSIT"}"""))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.error").value("Conflict"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void patchMissingStatusReturns400() throws Exception {
        asAdmin();

        mockMvc.perform(patch("/api/parcels/{id}/status", UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    @WithMockUser(roles = "CUSTOMER")
    void getHistoryReturnsChronologicalList() throws Exception {
        asCustomer();
        UUID id = UUID.randomUUID();
        DocumentParcel parcel =
                new DocumentParcel("A", "B", "X", "Y", new BigDecimal("1"));
        StatusHistoryResponse pending = StatusHistoryResponse.from(
                new ParcelStatusHistory(parcel, DeliveryStatus.PENDING, "Parcel registered"));
        when(statusService.getHistory(eq(id), eq(CUSTOMER))).thenReturn(List.of(pending));

        mockMvc.perform(get("/api/parcels/{id}/history", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$[0].status").value("PENDING"))
                .andExpect(jsonPath("$[0].description").value("Parcel registered"));
    }

    @Test
    @WithMockUser(roles = "CUSTOMER")
    void malformedUuidReturns400() throws Exception {
        mockMvc.perform(get("/api/parcels/{id}", "not-a-uuid"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void unexpectedFailureReturns500WithoutLeaking() throws Exception {
        // A bug (or DB outage) mid-request must surface as a SAFE generic
        // 500: no message from the exception, no stack trace, no internals.
        asAdmin();
        when(parcelService.findAll()).thenThrow(new RuntimeException("db password=hunter2"));

        MvcResult result = mockMvc.perform(get("/api/parcels"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.status").value(500))
                .andExpect(jsonPath("$.error").value("Internal Server Error"))
                .andReturn();

        String body = result.getResponse().getContentAsString();
        assertTrue(!body.contains("hunter2"), "must not leak exception details");
        assertTrue(!body.contains("RuntimeException"), "must not leak class names");
        assertTrue(!body.toLowerCase().contains("stacktrace"), "must not leak traces");
    }
}
