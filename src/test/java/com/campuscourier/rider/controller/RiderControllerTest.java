package com.campuscourier.rider.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.campuscourier.common.exception.RiderHasActiveParcelsException;
import com.campuscourier.common.exception.RiderNotFoundException;
import com.campuscourier.parcel.dto.ParcelResponse;
import com.campuscourier.parcel.model.DocumentParcel;
import com.campuscourier.rider.dto.RiderResponse;
import com.campuscourier.rider.model.DispatchRider;
import com.campuscourier.rider.service.RiderService;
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

/**
 * HTTP tests for RiderController WITHOUT a database or server.
 * Security filters stay ON: management is ADMIN-only, /me is the
 * rider's own view; other roles and anonymous callers are refused.
 */
@WebMvcTest(RiderController.class)
class RiderControllerTest extends ControllerSliceBase {

    @MockitoBean
    private RiderService riderService;

    private static final User ADMIN = TestUsers.admin();

    private static RiderResponse yawResponse() {
        return RiderResponse.from(new DispatchRider("Yaw Mensah", "0244123456"));
    }

    private static String validRegisterJson() {
        return """
                {
                  "fullName": "Yaw Mensah",
                  "phoneNumber": "0244123456"
                }
                """;
    }

    private void asAdmin() {
        when(authService.requireUser()).thenReturn(ADMIN);
        when(authService.isAdmin(any())).thenReturn(true);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminCanRegisterRider() throws Exception {
        RiderResponse response = yawResponse();
        when(riderService.register(any())).thenReturn(response);

        mockMvc.perform(post("/api/riders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validRegisterJson()))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.fullName").value("Yaw Mensah"))
                .andExpect(jsonPath("$.phoneNumber").value("0244123456"))
                .andExpect(jsonPath("$.available").value(true));

        verify(riderService).register(any());
    }

    @Test
    @WithMockUser(roles = "CUSTOMER")
    void customerCannotRegisterRider() throws Exception {
        mockMvc.perform(post("/api/riders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validRegisterJson()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    void unauthenticatedRegisterIsRejected() throws Exception {
        mockMvc.perform(post("/api/riders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validRegisterJson()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void postBlankNameReturns400WithErrorShape() throws Exception {
        String invalid = """
                {
                  "fullName": "",
                  "phoneNumber": "0244123456"
                }
                """;

        mockMvc.perform(post("/api/riders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalid))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message").exists())
                .andExpect(jsonPath("$.path").value("/api/riders"))
                .andExpect(jsonPath("$.timestamp").exists());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminListsAllRiders() throws Exception {
        asAdmin();
        when(riderService.findAll()).thenReturn(List.of(yawResponse()));

        mockMvc.perform(get("/api/riders"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$[0].fullName").value("Yaw Mensah"));

        verify(riderService).findAll();
    }

    @Test
    @WithMockUser(roles = "RIDER")
    void riderCannotListAllRiders() throws Exception {
        mockMvc.perform(get("/api/riders"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void getAvailableRidersReturns200() throws Exception {
        when(riderService.findAvailable()).thenReturn(List.of(yawResponse()));

        mockMvc.perform(get("/api/riders/available"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].available").value(true));

        verify(riderService).findAvailable();
    }

    @Test
    @WithMockUser(username = "rider@test.local", roles = "RIDER")
    void riderViewsOwnProfile() throws Exception {
        User rider = TestUsers.riderUser();
        when(authService.requireUser()).thenReturn(rider);
        when(riderService.findMyProfile(rider)).thenReturn(yawResponse());

        mockMvc.perform(get("/api/riders/me"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Yaw Mensah"));
    }

    @Test
    @WithMockUser(username = "rider@test.local", roles = "RIDER")
    void riderViewsOwnParcels() throws Exception {
        User rider = TestUsers.riderUser();
        when(authService.requireUser()).thenReturn(rider);
        ParcelResponse parcel = ParcelResponse.from(
                new DocumentParcel("A", "B", "X", "Y", new BigDecimal("1")));
        when(riderService.findMyParcels(rider)).thenReturn(List.of(parcel));

        mockMvc.perform(get("/api/riders/me/parcels"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$[0].trackingId").value(parcel.getTrackingId()));
    }

    @Test
    @WithMockUser(roles = "CUSTOMER")
    void customerCannotViewRiderProfile() throws Exception {
        mockMvc.perform(get("/api/riders/me"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void getByIdReturns200() throws Exception {
        UUID id = UUID.randomUUID();
        when(riderService.findById(id)).thenReturn(yawResponse());

        mockMvc.perform(get("/api/riders/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Yaw Mensah"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void getByUnknownIdReturns404() throws Exception {
        UUID id = UUID.randomUUID();
        when(riderService.findById(id))
                .thenThrow(new RiderNotFoundException("Rider not found with id: " + id));

        mockMvc.perform(get("/api/riders/{id}", id))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.path").value("/api/riders/" + id));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void putValidUpdateReturns200() throws Exception {
        UUID id = UUID.randomUUID();
        when(riderService.update(eq(id), any())).thenReturn(yawResponse());

        String updateJson = """
                {
                  "fullName": "Yaw Mensah",
                  "phoneNumber": "0277777777"
                }
                """;

        mockMvc.perform(put("/api/riders/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.phoneNumber").value("0244123456"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void putInvalidPhoneReturns400() throws Exception {
        UUID id = UUID.randomUUID();

        String updateJson = """
                {
                  "fullName": "Yaw Mensah",
                  "phoneNumber": ""
                }
                """;

        mockMvc.perform(put("/api/riders/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateJson))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void deleteExistingReturns204() throws Exception {
        UUID id = UUID.randomUUID();

        mockMvc.perform(delete("/api/riders/{id}", id))
                .andExpect(status().isNoContent());

        verify(riderService).delete(id);
    }

    @Test
    @WithMockUser(roles = "RIDER")
    void riderCannotDeleteRider() throws Exception {
        mockMvc.perform(delete("/api/riders/{id}", UUID.randomUUID()))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void deleteUnknownRiderReturns404() throws Exception {
        UUID id = UUID.randomUUID();
        doThrow(new RiderNotFoundException("Rider not found with id: " + id))
                .when(riderService).delete(id);

        mockMvc.perform(delete("/api/riders/{id}", id))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void deleteRiderWithActiveParcelsReturns409() throws Exception {
        UUID id = UUID.randomUUID();
        doThrow(new RiderHasActiveParcelsException(
                        "Cannot delete rider with active parcels: " + id))
                .when(riderService).delete(id);

        mockMvc.perform(delete("/api/riders/{id}", id))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.error").value("Conflict"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void getRiderParcelsReturns200WithList() throws Exception {
        UUID riderId = UUID.randomUUID();
        ParcelResponse parcel = ParcelResponse.from(
                new DocumentParcel("A", "B", "X", "Y", new BigDecimal("1")));
        when(riderService.findParcelsByRider(riderId)).thenReturn(List.of(parcel));

        mockMvc.perform(get("/api/riders/{riderId}/parcels", riderId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$[0].trackingId").value(parcel.getTrackingId()));
    }
}
