package com.campuscourier.pricing.controller;

import com.campuscourier.pricing.config.PricingProperties;
import com.campuscourier.pricing.dto.CalculatePricingRequest;
import com.campuscourier.pricing.dto.PricingResponse;
import com.campuscourier.pricing.service.PricingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Delivery pricing API. Thin controller: validate, delegate to
 * PricingService, return the DTO. No math lives here.
 */
@Tag(name = "Pricing", description = "Itemized delivery quotes and the current rate card. CUSTOMER or ADMIN.")
@RestController
@RequestMapping("/api/pricing")
public class PricingController {

    private final PricingService pricingService;

    public PricingController(PricingService pricingService) {
        this.pricingService = pricingService;
    }

    /** Itemized quote for a stored parcel. Parcel → 404, bad input → 400. */
    @Operation(summary = "Quote a delivery",
            description = "handlingFee (polymorphic) + weight x rate + distance x rate, plus 25% express surcharge when requested. All BigDecimal, 2dp HALF_UP. 404 for unknown parcels, 400 for bad input.")
    @PostMapping("/calculate")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'ADMIN')")
    public ResponseEntity<PricingResponse> calculate(
            @Valid @RequestBody CalculatePricingRequest request) {
        return ResponseEntity.ok(pricingService.calculateForParcel(
                request.getParcelId(), request.getDistanceInKm(), request.isExpress()));
    }

    /** Current rates (weight, distance, express %). CUSTOMER/ADMIN. */
    @Operation(summary = "Current rates",
            description = "The exact weight/distance/express rates the calculator uses.")
    @GetMapping("/rates")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'ADMIN')")
    public ResponseEntity<PricingProperties> rates() {
        return ResponseEntity.ok(pricingService.getRates());
    }
}
