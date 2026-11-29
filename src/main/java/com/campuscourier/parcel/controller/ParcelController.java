package com.campuscourier.parcel.controller;

import com.campuscourier.auth.service.AuthService;
import com.campuscourier.parcel.dto.CreateParcelRequest;
import com.campuscourier.parcel.dto.ParcelResponse;
import com.campuscourier.parcel.dto.StatusHistoryResponse;
import com.campuscourier.parcel.dto.TrackingResponse;
import com.campuscourier.parcel.dto.UpdateParcelRequest;
import com.campuscourier.parcel.dto.UpdateParcelStatusRequest;
import com.campuscourier.parcel.service.ParcelService;
import com.campuscourier.parcel.service.ParcelStatusService;
import com.campuscourier.user.model.User;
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
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Parcel REST API.
 *
 * THIN controllers on purpose: each method validates input (@Valid),
 * checks the ROLE (@PreAuthorize), delegates to a service, and shapes
 * the HTTP response. Ownership (whose parcel is this?) is enforced
 * inside the services — roles alone cannot express "mine vs theirs".
 */
@Tag(name = "Parcels", description = "Parcel registration, lookup, tracking and delivery-status changes. All endpoints need a Bearer token.")
@RestController
@RequestMapping("/api/parcels")
public class ParcelController {

    private final ParcelService parcelService;
    private final ParcelStatusService statusService;
    private final AuthService authService;

    public ParcelController(ParcelService parcelService,
                            ParcelStatusService statusService,
                            AuthService authService) {
        this.parcelService = parcelService;
        this.statusService = statusService;
        this.authService = authService;
    }

    @Operation(summary = "Register a parcel",
            description = "CUSTOMER or ADMIN. Creates a PENDING parcel owned by the caller. 201 + Location on success, 400 on invalid input, 401 without token, 403 for RIDER.")
    @PostMapping
    @PreAuthorize("hasAnyRole('CUSTOMER', 'ADMIN')")
    public ResponseEntity<ParcelResponse> create(@Valid @RequestBody CreateParcelRequest request) {
        User owner = authService.requireUser();
        ParcelResponse created = parcelService.create(request, owner);
        return ResponseEntity
                .created(URI.create("/api/parcels/" + created.getId()))
                .body(created);
    }

    @Operation(summary = "List parcels (role-scoped)",
            description = "ADMIN sees everything, CUSTOMER sees only their own, RIDER gets 403 here (use GET /api/riders/me/parcels). 200 with a JSON array (possibly empty).")
    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'CUSTOMER')")
    public ResponseEntity<List<ParcelResponse>> findAll() {
        User me = authService.requireUser();
        if (authService.isAdmin(me)) {
            return ResponseEntity.ok(parcelService.findAll());
        }
        return ResponseEntity.ok(parcelService.findByOwner(me));
    }

    @Operation(summary = "Get one parcel",
            description = "Visible to ADMIN, the owning customer, or the assigned rider — anyone else gets 404 (no existence leak). 400 for a malformed UUID.")
    @GetMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ParcelResponse> findById(@PathVariable UUID id) {
        return ResponseEntity.ok(parcelService.findById(id, authService.requireUser()));
    }

    @Operation(summary = "Track a parcel",
            description = "Full view: parcel details + assigned rider (if any) + chronological history. Same visibility rule as single-parcel lookup. 404 for unknown codes.")
    @GetMapping("/track/{trackingId}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<TrackingResponse> track(@PathVariable String trackingId) {
        return ResponseEntity.ok(
                statusService.trackByTrackingId(trackingId, authService.requireUser()));
    }

    @Operation(summary = "Update parcel details (ADMIN)",
            description = "Replaces sender/recipient/pickup/destination/weight. Status, rider and fees cannot be changed here. 200, 400, 401, 403, 404.")
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ParcelResponse> update(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateParcelRequest request) {
        return ResponseEntity.ok(parcelService.update(id, request));
    }

    @Operation(summary = "Delete a parcel (ADMIN)",
            description = "Removes the parcel and its status history; frees the rider when idle. 204, 404. Never touches rider profiles.")
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        parcelService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Assign a rider (ADMIN)",
            description = "Atomically: parcel PENDING→ASSIGNED, rider linked and marked unavailable, history row written. 409 for busy rider or non-PENDING parcel; 404 for unknown ids.")
    @PostMapping("/{parcelId}/assign/{riderId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ParcelResponse> assignRider(
            @PathVariable UUID parcelId,
            @PathVariable UUID riderId) {
        return ResponseEntity.ok(parcelService.assignRider(parcelId, riderId));
    }

    @Operation(summary = "Advance or cancel a parcel",
            description = "ADMINs any parcel; RIDERs only parcels assigned to them; CUSTOMERs get 403. Illegal steps and terminal states return 409. Terminal moves free idle riders.")
    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('ADMIN', 'RIDER')")
    public ResponseEntity<ParcelResponse> changeStatus(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateParcelStatusRequest request) {
        return ResponseEntity.ok(
                statusService.changeStatus(id, request, authService.requireUser()));
    }

    @Operation(summary = "Parcel status history",
            description = "Chronological trail (changedAt ascending) for a visible parcel. Same visibility rule as single-parcel lookup.")
    @GetMapping("/{id}/history")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<List<StatusHistoryResponse>> getHistory(
            @PathVariable UUID id) {
        return ResponseEntity.ok(statusService.getHistory(id, authService.requireUser()));
    }
}
