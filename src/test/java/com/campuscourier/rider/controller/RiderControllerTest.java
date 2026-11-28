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
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/**
 * HTTP tests for RiderController WITHOUT a database or server.
 * @WebMvcTest starts only the web layer; RiderService is a Mockito fake.
 */
@WebMvcTest(RiderController.class)
class RiderControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private RiderService riderService;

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

    @Test
    void postValidRiderReturns201WithLocationAndBody() throws Exception {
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
                .andExpect(jsonPath("$.path").value("/api/riders"));
    }

    @Test
    void getAllRidersReturns200WithList() throws Exception {
        when(riderService.findAll()).thenReturn(List.of(yawResponse()));

        mockMvc.perform(get("/api/riders"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$[0].fullName").value("Yaw Mensah"));
    }

    @Test
    void getAvailableRidersReturns200() throws Exception {
        when(riderService.findAvailable()).thenReturn(List.of(yawResponse()));

        mockMvc.perform(get("/api/riders/available"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].available").value(true));

        verify(riderService).findAvailable();
    }

    @Test
    void getByIdReturns200() throws Exception {
        RiderResponse response = yawResponse();
        UUID id = UUID.randomUUID();
        when(riderService.findById(id)).thenReturn(response);

        mockMvc.perform(get("/api/riders/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Yaw Mensah"));
    }

    @Test
    void getByUnknownIdReturns404() throws Exception {
        UUID id = UUID.randomUUID();
        when(riderService.findById(id))
                .thenThrow(new RiderNotFoundException("Rider not found with id: " + id));

        mockMvc.perform(get("/api/riders/{id}", id))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"));
    }

    @Test
    void putValidUpdateReturns200() throws Exception {
        RiderResponse response = yawResponse();
        UUID id = UUID.randomUUID();
        when(riderService.update(eq(id), any())).thenReturn(response);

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
    void deleteRiderWithoutParcelsReturns204() throws Exception {
        UUID id = UUID.randomUUID();

        mockMvc.perform(delete("/api/riders/{id}", id))
                .andExpect(status().isNoContent());

        verify(riderService).delete(id);
    }

    @Test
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
