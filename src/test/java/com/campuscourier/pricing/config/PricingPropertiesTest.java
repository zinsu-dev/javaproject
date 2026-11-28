package com.campuscourier.pricing.config;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

/**
 * Pricing rate defaults. No Spring needed: defaults live in field
 * initializers, so plain construction proves them. Property-file
 * overrides are proven by the running app (GET /api/pricing/rates).
 */
class PricingPropertiesTest {

    @Test
    void mvpDefaultsMatchSpecification() {
        PricingProperties pricing = new PricingProperties();

        assertEquals(new BigDecimal("200"), pricing.getWeightRatePerKg());
        assertEquals(new BigDecimal("100"), pricing.getDistanceRatePerKm());
        assertEquals(new BigDecimal("25"), pricing.getExpressSurchargePercentage());
    }

    @Test
    void ratesAreMutableForReconfiguration() {
        PricingProperties pricing = new PricingProperties();
        pricing.setWeightRatePerKg(new BigDecimal("250"));
        pricing.setDistanceRatePerKm(new BigDecimal("120"));
        pricing.setExpressSurchargePercentage(new BigDecimal("10"));

        assertEquals(new BigDecimal("250"), pricing.getWeightRatePerKg());
        assertEquals(new BigDecimal("120"), pricing.getDistanceRatePerKm());
        assertEquals(new BigDecimal("10"), pricing.getExpressSurchargePercentage());
    }
}
