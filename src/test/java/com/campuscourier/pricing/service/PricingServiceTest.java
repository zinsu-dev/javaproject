package com.campuscourier.pricing.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.campuscourier.common.exception.ParcelNotFoundException;
import com.campuscourier.parcel.model.BulkFreight;
import com.campuscourier.parcel.model.DocumentParcel;
import com.campuscourier.parcel.model.FragileParcel;
import com.campuscourier.parcel.model.Parcel;
import com.campuscourier.parcel.repository.ParcelRepository;
import com.campuscourier.pricing.config.PricingProperties;
import com.campuscourier.pricing.dto.PricingResponse;
import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * Pricing math tests WITHOUT Spring or a database. ParcelRepository is
 * faked; PricingProperties uses real MVP defaults (200 / 100 / 25%).
 * Amounts assert with BigDecimal.equals on scale-2 values — exact value
 * AND exact scale, so silent rounding changes fail loudly.
 */
@ExtendWith(MockitoExtension.class)
class PricingServiceTest {

    @Mock
    private ParcelRepository parcelRepository;

    private PricingService pricingService;

    @BeforeEach
    void setUp() {
        // Real defaults, exactly as application.properties declares them.
        pricingService = new PricingService(parcelRepository, new PricingProperties());
    }

    private static DocumentParcel document(BigDecimal weight) {
        return new DocumentParcel("Ama", "Kofi", "Hall A", "Library", weight);
    }

    // ---------- per-type pricing (polymorphic handling fee flows through) ----------

    @Test
    void documentParcelPricing() {
        // 500 + 2.0×200 + 3.0×100 = 500 + 400 + 300 = 1200, no express.
        PricingResponse quote = pricingService.calculate(
                document(new BigDecimal("2.000")), new BigDecimal("3.000"), false);

        assertEquals(new BigDecimal("500.00"), quote.getHandlingFee());
        assertEquals(new BigDecimal("400.00"), quote.getWeightCharge());
        assertEquals(new BigDecimal("300.00"), quote.getDistanceCharge());
        assertEquals(new BigDecimal("0.00"), quote.getExpressSurcharge());
        assertEquals(new BigDecimal("1200.00"), quote.getTotalFee());
        assertEquals("NGN", quote.getCurrency());
        assertEquals("DOCUMENT", quote.getParcelType().name());
    }

    @Test
    void fragileParcelPricing() {
        // 1500 + 1.5×200 + 2.0×100 = 1500 + 300 + 200 = 2000.
        PricingResponse quote = pricingService.calculate(
                new FragileParcel("A", "B", "X", "Y", new BigDecimal("1.500")),
                new BigDecimal("2.000"), false);

        assertEquals(new BigDecimal("1500.00"), quote.getHandlingFee());
        assertEquals(new BigDecimal("300.00"), quote.getWeightCharge());
        assertEquals(new BigDecimal("200.00"), quote.getDistanceCharge());
        assertEquals(new BigDecimal("2000.00"), quote.getTotalFee());
    }

    @Test
    void bulkFreightPricing() {
        // 3000 + 10×200 + 5×100 = 3000 + 2000 + 500 = 5500.
        PricingResponse quote = pricingService.calculate(
                new BulkFreight("D", "S", "G", "F", new BigDecimal("10.000")),
                new BigDecimal("5.000"), false);

        assertEquals(new BigDecimal("3000.00"), quote.getHandlingFee());
        assertEquals(new BigDecimal("2000.00"), quote.getWeightCharge());
        assertEquals(new BigDecimal("500.00"), quote.getDistanceCharge());
        assertEquals(new BigDecimal("5500.00"), quote.getTotalFee());
    }

    // ---------- express ----------

    @Test
    void expressAdds25PercentOfBase() {
        // Base 1200 (as in documentParcelPricing) → surcharge 300 → 1500.
        PricingResponse quote = pricingService.calculate(
                document(new BigDecimal("2.000")), new BigDecimal("3.000"), true);

        assertEquals(new BigDecimal("300.00"), quote.getExpressSurcharge());
        assertEquals(new BigDecimal("1500.00"), quote.getTotalFee());
    }

    @Test
    void nonExpressSurchargeIsZeroWithScale() {
        PricingResponse quote = pricingService.calculate(
                document(new BigDecimal("1.000")), new BigDecimal("1.000"), false);

        assertEquals(new BigDecimal("0.00"), quote.getExpressSurcharge());
    }

    // ---------- rounding ----------

    @Test
    void halfUpRoundingOnSurcharge() {
        // weight 0.0002kg × 200 = 0.04; distance 0.001km × 100 = 0.10;
        // base = 500.14; 25% = 125.035 → HALF_UP → 125.04; total 625.18.
        PricingResponse quote = pricingService.calculate(
                document(new BigDecimal("0.0002")), new BigDecimal("0.001"), true);

        assertEquals(new BigDecimal("0.04"), quote.getWeightCharge());
        assertEquals(new BigDecimal("0.10"), quote.getDistanceCharge());
        assertEquals(new BigDecimal("125.04"), quote.getExpressSurcharge());
        assertEquals(new BigDecimal("625.18"), quote.getTotalFee());
    }

    @Test
    void customRatesApply() {
        // Setters exist so rates stay configurable AND testable.
        PricingProperties custom = new PricingProperties();
        custom.setWeightRatePerKg(new BigDecimal("99.99"));
        PricingService customPricing = new PricingService(parcelRepository, custom);

        // 1.005kg × 99.99 = 100.48995 → 100.49.
        PricingResponse quote = customPricing.calculate(
                document(new BigDecimal("1.005")), new BigDecimal("1.000"), false);

        assertEquals(new BigDecimal("100.49"), quote.getWeightCharge());
    }

    // ---------- validation ----------

    @Test
    void zeroDistanceIsRejected() {
        Parcel parcel = document(new BigDecimal("1.000"));

        assertThrows(IllegalArgumentException.class, () ->
                pricingService.calculate(parcel, BigDecimal.ZERO, false));
    }

    @Test
    void negativeDistanceIsRejected() {
        Parcel parcel = document(new BigDecimal("1.000"));

        assertThrows(IllegalArgumentException.class, () ->
                pricingService.calculate(parcel, new BigDecimal("-2"), false));
    }

    @Test
    void nullDistanceIsRejected() {
        Parcel parcel = document(new BigDecimal("1.000"));

        assertThrows(IllegalArgumentException.class, () ->
                pricingService.calculate(parcel, null, false));
    }

    @Test
    void missingParcelThrows404() {
        UUID id = UUID.randomUUID();
        when(parcelRepository.findById(id)).thenReturn(Optional.empty());

        assertThrows(ParcelNotFoundException.class, () ->
                pricingService.calculateForParcel(id, new BigDecimal("5"), false));
    }

    @Test
    void existingParcelFlowsThroughRepository() {
        DocumentParcel parcel = document(new BigDecimal("2.000"));
        UUID id = UUID.randomUUID();
        when(parcelRepository.findById(id)).thenReturn(Optional.of(parcel));

        PricingResponse quote =
                pricingService.calculateForParcel(id, new BigDecimal("3.000"), false);

        assertEquals(parcel.getTrackingId(), quote.getTrackingId());
        assertEquals(new BigDecimal("1200.00"), quote.getTotalFee());
    }

    @Test
    void unusedRepositoryStubIsNeverTouchedByPureMath() {
        // calculate(Parcel, ...) must not hit the database at all.
        PricingResponse quote = pricingService.calculate(
                document(new BigDecimal("1.000")), new BigDecimal("1.000"), false);

        assertEquals(new BigDecimal("800.00"), quote.getTotalFee());
        org.mockito.Mockito.verifyNoInteractions(parcelRepository);
    }

    @Test
    void pricingFailuresNeverModifyParcelRecords() {
        // Pricing is pure read-only math: the lookup may succeed or fail,
        // but no write to the parcel table ever happens on this path.
        DocumentParcel parcel = document(new BigDecimal("2.000"));
        UUID id = UUID.randomUUID();
        when(parcelRepository.findById(id)).thenReturn(Optional.of(parcel));

        pricingService.calculateForParcel(id, new BigDecimal("3.000"), true);

        verify(parcelRepository, never()).save(any());
        verify(parcelRepository, never()).delete(any());
        verify(parcelRepository, never()).deleteById(any());
    }
}
