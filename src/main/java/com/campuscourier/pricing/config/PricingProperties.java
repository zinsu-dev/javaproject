package com.campuscourier.pricing.config;

import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;
import org.springframework.validation.annotation.Validated;

/**
 * Delivery pricing rates, bound from application.properties:
 *
 *   courier.pricing.weight-rate-per-kg=200
 *   courier.pricing.distance-rate-per-km=100
 *   courier.pricing.express-surcharge-percentage=25
 *
 * WHY A SEPARATE CLASS: rates live OUTSIDE the pricing math, so changing
 * a price means editing configuration — never Java code, never a
 * redeploy of logic. Field initializers are the MVP defaults; any value
 * present in properties overrides them. @Positive is validated at
 * startup: a zero/negative rate fails fast instead of silently
 * undercharging customers.
 */
@Component
@ConfigurationProperties(prefix = "courier.pricing")
@Validated
public class PricingProperties {

    /** Naira charged per kilogram of parcel weight. */
    @Positive(message = "courier.pricing.weight-rate-per-kg must be greater than zero")
    private BigDecimal weightRatePerKg = new BigDecimal("200");

    /** Naira charged per kilometre of delivery distance. */
    @Positive(message = "courier.pricing.distance-rate-per-km must be greater than zero")
    private BigDecimal distanceRatePerKm = new BigDecimal("100");

    /** Express surcharge as a percentage of the base cost (25 = 25%). */
    @Positive(message = "courier.pricing.express-surcharge-percentage must be greater than zero")
    private BigDecimal expressSurchargePercentage = new BigDecimal("25");

    public BigDecimal getWeightRatePerKg() {
        return weightRatePerKg;
    }

    public void setWeightRatePerKg(BigDecimal weightRatePerKg) {
        this.weightRatePerKg = weightRatePerKg;
    }

    public BigDecimal getDistanceRatePerKm() {
        return distanceRatePerKm;
    }

    public void setDistanceRatePerKm(BigDecimal distanceRatePerKm) {
        this.distanceRatePerKm = distanceRatePerKm;
    }

    public BigDecimal getExpressSurchargePercentage() {
        return expressSurchargePercentage;
    }

    public void setExpressSurchargePercentage(BigDecimal expressSurchargePercentage) {
        this.expressSurchargePercentage = expressSurchargePercentage;
    }
}
