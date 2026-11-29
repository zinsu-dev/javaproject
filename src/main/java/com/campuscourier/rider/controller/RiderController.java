package com.campuscourier.rider.controller;

import com.campuscourier.auth.service.AuthService;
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
import org.springframework.security.access.prepost.PreAuthorize;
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
 * Dispatch profiles are sensitive (names, phone numbers): every
 * management endpoint is ADMIN-only. The two /me endpoints serve the
 * logged-in rider's own profile and parcels.
 */
@RestController
@RequestMapping("/api/riders")
public class RiderController {

    private final RiderService riderService;
    private final AuthService authService;

    public RiderController(RiderService riderService, AuthService authService) {
        this.riderService = riderService;
        this.authService = authService;
    }

    /** Register a dispatch profile → 201 (ADMIN only). */
    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<RiderResponse> register(@Valid @RequestBody CreateRiderRequest request) {
        RiderResponse created = riderService.register(request);
        return ResponseEntity
                .created(URI.create("/api/riders/" + created.getId()))
                .body(created);
    }

    /** List every rider (ADMIN only — dispatch board). */
    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<RiderResponse>> findAll() {
        return ResponseEntity.ok(riderService.findAll());
    }

    /**
     * List free riders (ADMIN only). Declared BEFORE /{id}: Spring always
     * prefers the literal "available" mapping over the id template, so
     * /available never lands in findById.
     */
    @GetMapping("/available")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<RiderResponse>> findAvailable() {
        return ResponseEntity.ok(riderService.findAvailable());
    }

    /** The logged-in rider's own profile (404 when unlinked). */
    @GetMapping("/me")
    @PreAuthorize("hasAnyRole('RIDER', 'ADMIN')")
    public ResponseEntity<RiderResponse> myProfile() {
        return ResponseEntity.ok(riderService.findMyProfile(authService.requireUser()));
    }

    /** Parcels assigned to the logged-in rider. */
    @GetMapping("/me/parcels")
    @PreAuthorize("hasAnyRole('RIDER', 'ADMIN')")
    public ResponseEntity<List<ParcelResponse>> myParcels() {
        return ResponseEntity.ok(riderService.findMyParcels(authService.requireUser()));
    }

    /** One rider by UUID (ADMIN only). A malformed UUID returns 400. */
    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<RiderResponse> findById(@PathVariable UUID id) {
        return ResponseEntity.ok(riderService.findById(id));
    }

    /** Replace a rider's editable details (ADMIN only). */
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<RiderResponse> update(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateRiderRequest request) {
        return ResponseEntity.ok(riderService.update(id, request));
    }

    /**
     * Delete a rider → 204 (ADMIN only). Refused with 409 while the rider
     * owns active parcels or protected parcel history (see RiderService).
     */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        riderService.delete(id);
        return ResponseEntity.noContent().build();
    }

    /** Parcel history of one rider, as ParcelResponse DTOs (ADMIN only). */
    @GetMapping("/{riderId}/parcels")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<ParcelResponse>> findParcelsByRider(
            @PathVariable UUID riderId) {
        return ResponseEntity.ok(riderService.findParcelsByRider(riderId));
    }
}
