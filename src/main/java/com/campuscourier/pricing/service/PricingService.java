package com.campuscourier.pricing.service;

import com.campuscourier.common.exception.ParcelNotFoundException;
import com.campuscourier.parcel.model.Parcel;
import com.campuscourier.parcel.repository.ParcelRepository;
import com.campuscourier.pricing.config.PricingProperties;
import com.campuscourier.pricing.dto.PricingResponse;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.UUID;
import org.springframework.stereotype.Service;

/**
 * The SINGLE owner of delivery-price math. Every customer-facing total
 * comes from here; parcel subclasses own ONLY their handling fee
 * (via polymorphic calculateHandlingFee()), and the entity-level
 * calculateTotalFee() covers only the handling portion.
 *
 * Formula (all BigDecimal, scale 2, HALF_UP):
 *   weightCharge    = weight × weightRate
 *   distanceCharge  = distance × distanceRate
 *   baseCost        = handlingFee + weightCharge + distanceCharge
 *   expressSurcharge = express ? baseCost × percentage / 100 : 0
 *   totalFee        = baseCost + expressSurcharge
 *
 * Stateless (no database writes): the same inputs always give the same
 * quote, which makes it trivially unit-testable.
 */
@Service
public class PricingService {

    /** Money scale + rounding used for every calculated amount. */
    public static final int MONEY_SCALE = 2;
    public static final RoundingMode MONEY_ROUNDING = RoundingMode.HALF_UP;

    public static final String CURRENCY = "NGN";

    private static final BigDecimal ONE_HUNDRED = new BigDecimal("100");

    private final ParcelRepository parcelRepository;
    private final PricingProperties pricing;

    public PricingService(ParcelRepository parcelRepository, PricingProperties pricing) {
        this.parcelRepository = parcelRepository;
        this.pricing = pricing;
    }

    /** Current rates (served by GET /api/pricing/rates). */
    public PricingProperties getRates() {
        return pricing;
    }

    /**
     * Quote for a stored parcel. Handling fee and weight come from the
     * parcel itself (handling via polymorphism — never duplicated here);
     * distance and express come from the request.
     */
    public PricingResponse calculateForParcel(UUID parcelId, BigDecimal distanceInKm, boolean express) {
        Parcel parcel = parcelRepository.findById(parcelId)
                .orElseThrow(() -> new ParcelNotFoundException(
                        "Parcel not found with id: " + parcelId));
        return calculate(parcel, distanceInKm, express);
    }

    /**
     * Core math, working on any Parcel: unit tests call this directly
     * with each subclass to prove polymorphic handling fees flow through.
     */
    public PricingResponse calculate(Parcel parcel, BigDecimal distanceInKm, boolean express) {
        requirePositive(distanceInKm, "distanceInKm");
        BigDecimal weight = parcel.getWeight();
        requirePositive(weight, "parcel weight");

        BigDecimal handlingFee = money(parcel.calculateHandlingFee());
        BigDecimal weightCharge = money(weight.multiply(pricing.getWeightRatePerKg()));
        BigDecimal distanceCharge = money(distanceInKm.multiply(pricing.getDistanceRatePerKm()));
        BigDecimal baseCost = handlingFee.add(weightCharge).add(distanceCharge);

        BigDecimal expressSurcharge = express
                ? money(baseCost.multiply(pricing.getExpressSurchargePercentage())
                        .divide(ONE_HUNDRED, MONEY_SCALE, MONEY_ROUNDING))
                : zeroMoney();

        BigDecimal totalFee = baseCost.add(expressSurcharge);
        return PricingResponse.from(parcel, distanceInKm, handlingFee,
                weightCharge, distanceCharge, expressSurcharge, totalFee, CURRENCY);
    }

    private static void requirePositive(BigDecimal value, String fieldName) {
        if (value == null || value.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException(fieldName + " must be greater than zero");
        }
    }

    private static BigDecimal money(BigDecimal amount) {
        return amount.setScale(MONEY_SCALE, MONEY_ROUNDING);
    }

    private static BigDecimal zeroMoney() {
        return BigDecimal.ZERO.setScale(MONEY_SCALE, MONEY_ROUNDING);
    }
}
