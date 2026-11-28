package com.campuscourier.pricing.controller;

import com.campuscourier.pricing.config.PricingProperties;
import com.campuscourier.pricing.dto.CalculatePricingRequest;
import com.campuscourier.pricing.dto.PricingResponse;
import com.campuscourier.pricing.service.PricingService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Delivery pricing API. Thin controller: validate, delegate to
 * PricingService, return the DTO. No math lives here.
 */
@RestController
@RequestMapping("/api/pricing")
public class PricingController {

    private final PricingService pricingService;

    public PricingController(PricingService pricingService) {
        this.pricingService = pricingService;
    }

    /** Itemized quote for a stored parcel. Parcel → 404, bad input → 400. */
    @PostMapping("/calculate")
    public ResponseEntity<PricingResponse> calculate(
            @Valid @RequestBody CalculatePricingRequest request) {
        return ResponseEntity.ok(pricingService.calculateForParcel(
                request.getParcelId(), request.getDistanceInKm(), request.isExpress()));
    }

    /** Current rates (weight, distance, express %) — same values the
     * calculator uses, so the frontend can show them honestly. */
    @GetMapping("/rates")
    public ResponseEntity<PricingProperties> rates() {
        return ResponseEntity.ok(pricingService.getRates());
    }
}
