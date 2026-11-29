package com.campuscourier.pricing.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.campuscourier.common.exception.ParcelNotFoundException;
import com.campuscourier.parcel.model.DocumentParcel;
import com.campuscourier.pricing.config.PricingProperties;
import com.campuscourier.pricing.dto.PricingResponse;
import com.campuscourier.pricing.service.PricingService;
import com.campuscourier.support.ControllerSliceBase;
import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/**
 * HTTP tests for PricingController WITHOUT a database or server.
 * Security filters stay ON: pricing is CUSTOMER/ADMIN only.
 */
@WebMvcTest(PricingController.class)
class PricingControllerTest extends ControllerSliceBase {

    @MockitoBean
    private PricingService pricingService;

    private static PricingResponse sampleQuote() {
        DocumentParcel parcel = new DocumentParcel(
                "Ama", "Kofi", "Hall A", "Library", new BigDecimal("2.000"));
        return PricingResponse.from(parcel, new BigDecimal("3.000"),
                new BigDecimal("500.00"), new BigDecimal("400.00"),
                new BigDecimal("300.00"), new BigDecimal("0.00"),
                new BigDecimal("1200.00"), "NGN");
    }

    private static String validCalculateJson(UUID parcelId) {
        return """
                {
                  "parcelId": "%s",
                  "distanceInKm": 3.0,
                  "express": true
                }
                """.formatted(parcelId);
    }

    @Test
    @WithMockUser(roles = "CUSTOMER")
    void calculateReturnsItemizedQuote() throws Exception {
        UUID parcelId = UUID.randomUUID();
        when(pricingService.calculateForParcel(eq(parcelId), any(), eq(true)))
                .thenReturn(sampleQuote());

        mockMvc.perform(post("/api/pricing/calculate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validCalculateJson(parcelId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.parcelType").value("DOCUMENT"))
                .andExpect(jsonPath("$.handlingFee").value(500.00))
                .andExpect(jsonPath("$.weightCharge").value(400.00))
                .andExpect(jsonPath("$.distanceCharge").value(300.00))
                .andExpect(jsonPath("$.expressSurcharge").value(0.00))
                .andExpect(jsonPath("$.totalFee").value(1200.00))
                .andExpect(jsonPath("$.currency").value("NGN"));
    }

    @Test
    @WithMockUser(roles = "CUSTOMER")
    void expressOmittedDefaultsToFalse() throws Exception {
        UUID parcelId = UUID.randomUUID();
        when(pricingService.calculateForParcel(eq(parcelId), any(), eq(false)))
                .thenReturn(sampleQuote());

        String withoutExpress = """
                {
                  "parcelId": "%s",
                  "distanceInKm": 5
                }
                """.formatted(parcelId);

        mockMvc.perform(post("/api/pricing/calculate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(withoutExpress))
                .andExpect(status().isOk());

        verify(pricingService).calculateForParcel(eq(parcelId), any(), eq(false));
    }

    @Test
    @WithMockUser(roles = "CUSTOMER")
    void calculateUnknownParcelReturns404() throws Exception {
        UUID parcelId = UUID.randomUUID();
        when(pricingService.calculateForParcel(eq(parcelId), any(), eq(false)))
                .thenThrow(new ParcelNotFoundException("Parcel not found with id: " + parcelId));

        mockMvc.perform(post("/api/pricing/calculate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validCalculateJson(parcelId).replace("true", "false")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    @WithMockUser(roles = "CUSTOMER")
    void calculateNegativeDistanceReturns400() throws Exception {
        UUID parcelId = UUID.randomUUID();

        String invalid = """
                {
                  "parcelId": "%s",
                  "distanceInKm": -2,
                  "express": false
                }
                """.formatted(parcelId);

        mockMvc.perform(post("/api/pricing/calculate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalid))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    @WithMockUser(roles = "CUSTOMER")
    void calculateMissingFieldsReturns400() throws Exception {
        mockMvc.perform(post("/api/pricing/calculate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    @WithMockUser(roles = "CUSTOMER")
    void ratesReturnsConfiguredValues() throws Exception {
        when(pricingService.getRates()).thenReturn(new PricingProperties());

        mockMvc.perform(get("/api/pricing/rates"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.weightRatePerKg").value(200))
                .andExpect(jsonPath("$.distanceRatePerKm").value(100))
                .andExpect(jsonPath("$.expressSurchargePercentage").value(25));
    }

    @Test
    @WithMockUser(roles = "RIDER")
    void riderCannotRequestPricing() throws Exception {
        mockMvc.perform(post("/api/pricing/calculate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"parcelId": "%s", "distanceInKm": 5, "express": false}
                                """.formatted(UUID.randomUUID())))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    void unauthenticatedPricingIsRejected() throws Exception {
        mockMvc.perform(get("/api/pricing/rates"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }
}
