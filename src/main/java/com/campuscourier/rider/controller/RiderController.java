package com.campuscourier.rider.controller;

import com.campuscourier.parcel.dto.ParcelResponse;
import com.campuscourier.rider.dto.CreateRiderRequest;
import com.campuscourier.rider.dto.RiderResponse;
import com.campuscourier.rider.dto.UpdateRiderRequest;
import com.campuscourier.rider.service.RiderService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Rider REST API.
 *
 * Same thin-controller rule as parcels: validate (@Valid), delegate to
 * RiderService, shape the HTTP response. No business rules here — in
 * particular, availability is never set directly; it only changes via
 * parcel assignment (see ParcelController.assignRider).
 */
@RestController
@RequestMapping("/api/riders")
public class RiderController {

    private final RiderService riderService;

    public RiderController(RiderService riderService) {
        this.riderService = riderService;
    }

    /** Register a rider → 201 Created + Location header + body. */
    @PostMapping
    public ResponseEntity<RiderResponse> register(@Valid @RequestBody CreateRiderRequest request) {
        RiderResponse created = riderService.register(request);
        return ResponseEntity
                .created(URI.create("/api/riders/" + created.getId()))
                .body(created);
    }

    /** List every rider (dispatch board). */
    @GetMapping
    public ResponseEntity<List<RiderResponse>> findAll() {
        return ResponseEntity.ok(riderService.findAll());
    }

    /**
     * List riders free for dispatch. Declared BEFORE /{id}: Spring always
     * prefers the literal "available" mapping over the id template, so
     * /available never lands in findById.
     */
    @GetMapping("/available")
    public ResponseEntity<List<RiderResponse>> findAvailable() {
        return ResponseEntity.ok(riderService.findAvailable());
    }

    /** Get one rider by UUID. A malformed UUID returns 400. */
    @GetMapping("/{id}")
    public ResponseEntity<RiderResponse> findById(@PathVariable UUID id) {
        return ResponseEntity.ok(riderService.findById(id));
    }

    /** Replace a rider's editable details (name, phone). */
    @PutMapping("/{id}")
    public ResponseEntity<RiderResponse> update(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateRiderRequest request) {
        return ResponseEntity.ok(riderService.update(id, request));
    }

    /**
     * Delete a rider → 204. Refused with 409 while the rider owns active
     * parcels or protected parcel history (see RiderService).
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        riderService.delete(id);
        return ResponseEntity.noContent().build();
    }

    /** Parcel history of one rider, as ParcelResponse DTOs. */
    @GetMapping("/{riderId}/parcels")
    public ResponseEntity<List<ParcelResponse>> findParcelsByRider(
            @PathVariable UUID riderId) {
        return ResponseEntity.ok(riderService.findParcelsByRider(riderId));
    }
}
