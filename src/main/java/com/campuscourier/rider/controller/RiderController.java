package com.campuscourier.rider.controller;

import com.campuscourier.auth.service.AuthService;
import com.campuscourier.parcel.dto.ParcelResponse;
import com.campuscourier.rider.dto.CreateRiderRequest;
import com.campuscourier.rider.dto.RiderResponse;
import com.campuscourier.rider.dto.UpdateRiderRequest;
import com.campuscourier.rider.service.RiderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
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
@Tag(name = "Riders", description = "Dispatch-rider profiles and the rider's own view. Management is ADMIN-only.")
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
    @Operation(summary = "Register a rider profile (ADMIN)",
            description = "Creates a dispatch profile (starts available). 201 + Location, 400 on invalid input.")
    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<RiderResponse> register(@Valid @RequestBody CreateRiderRequest request) {
        RiderResponse created = riderService.register(request);
        return ResponseEntity
                .created(URI.create("/api/riders/" + created.getId()))
                .body(created);
    }

    /** List every rider (ADMIN only — dispatch board). */
    @Operation(summary = "List all riders (ADMIN)",
            description = "Dispatch board. 200 with a JSON array (possibly empty).")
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
    @Operation(summary = "List free riders (ADMIN)",
            description = "Only riders with available=true. Used to pick who to dispatch.")
    @GetMapping("/available")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<RiderResponse>> findAvailable() {
        return ResponseEntity.ok(riderService.findAvailable());
    }

    /** The logged-in rider's own profile (404 when unlinked). */
    @Operation(summary = "My rider profile",
            description = "The dispatch profile linked to the logged-in rider login. 404 when unlinked.")
    @GetMapping("/me")
    @PreAuthorize("hasAnyRole('RIDER', 'ADMIN')")
    public ResponseEntity<RiderResponse> myProfile() {
        return ResponseEntity.ok(riderService.findMyProfile(authService.requireUser()));
    }

    /** Parcels assigned to the logged-in rider. */
    @Operation(summary = "My assigned parcels",
            description = "Current and historical parcels of the logged-in rider, oldest API contract first.")
    @GetMapping("/me/parcels")
    @PreAuthorize("hasAnyRole('RIDER', 'ADMIN')")
    public ResponseEntity<List<ParcelResponse>> myParcels() {
        return ResponseEntity.ok(riderService.findMyParcels(authService.requireUser()));
    }

    /** One rider by UUID (ADMIN only). A malformed UUID returns 400. */
    @Operation(summary = "Get one rider (ADMIN)",
            description = "400 for a malformed UUID, 404 for unknown ids.")
    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<RiderResponse> findById(@PathVariable UUID id) {
        return ResponseEntity.ok(riderService.findById(id));
    }

    /** Replace a rider's editable details (ADMIN only). */
    @Operation(summary = "Update a rider (ADMIN)",
            description = "Replaces name/phone. Availability is never set directly.")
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
    @Operation(summary = "Delete a rider (ADMIN)",
            description = "204 on success. 409 while the rider owns active parcels or protected history — history is never silently deleted.")
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        riderService.delete(id);
        return ResponseEntity.noContent().build();
    }

    /** Parcel history of one rider, as ParcelResponse DTOs (ADMIN only). */
    @Operation(summary = "Rider parcel history (ADMIN)",
            description = "All parcels ever assigned to a rider, as ParcelResponse DTOs.")
    @GetMapping("/{riderId}/parcels")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<ParcelResponse>> findParcelsByRider(
            @PathVariable UUID riderId) {
        return ResponseEntity.ok(riderService.findParcelsByRider(riderId));
    }
}
