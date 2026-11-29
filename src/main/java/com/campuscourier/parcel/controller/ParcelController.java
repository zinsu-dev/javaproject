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

    /** Register a parcel for the logged-in customer → 201 Created. */
    @PostMapping
    @PreAuthorize("hasAnyRole('CUSTOMER', 'ADMIN')")
    public ResponseEntity<ParcelResponse> create(@Valid @RequestBody CreateParcelRequest request) {
        User owner = authService.requireUser();
        ParcelResponse created = parcelService.create(request, owner);
        return ResponseEntity
                .created(URI.create("/api/parcels/" + created.getId()))
                .body(created);
    }

    /**
     * List parcels. ADMINs see everything; CUSTOMERs see only their own.
     * RIDERs use GET /api/riders/me/parcels instead (403 here).
     */
    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'CUSTOMER')")
    public ResponseEntity<List<ParcelResponse>> findAll() {
        User me = authService.requireUser();
        if (authService.isAdmin(me)) {
            return ResponseEntity.ok(parcelService.findAll());
        }
        return ResponseEntity.ok(parcelService.findByOwner(me));
    }

    /** One parcel by UUID — owner, assigned rider, or ADMIN (else 404). */
    @GetMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ParcelResponse> findById(@PathVariable UUID id) {
        return ResponseEntity.ok(parcelService.findById(id, authService.requireUser()));
    }

    /** Track by the CC-XXXXXXXX code: parcel + rider + full history. */
    @GetMapping("/track/{trackingId}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<TrackingResponse> track(@PathVariable String trackingId) {
        return ResponseEntity.ok(
                statusService.trackByTrackingId(trackingId, authService.requireUser()));
    }

    /** Replace the editable delivery details of a parcel (ADMIN only). */
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ParcelResponse> update(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateParcelRequest request) {
        return ResponseEntity.ok(parcelService.update(id, request));
    }

    /** Delete a parcel → 204 No Content (ADMIN only). */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        parcelService.delete(id);
        return ResponseEntity.noContent().build();
    }

    /** Dispatch: assign an available rider (ADMIN only, atomic). */
    @PostMapping("/{parcelId}/assign/{riderId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ParcelResponse> assignRider(
            @PathVariable UUID parcelId,
            @PathVariable UUID riderId) {
        return ResponseEntity.ok(parcelService.assignRider(parcelId, riderId));
    }

    /** Advance (or cancel) a parcel. ADMINs any parcel; RIDERs only their own. */
    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('ADMIN', 'RIDER')")
    public ResponseEntity<ParcelResponse> changeStatus(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateParcelStatusRequest request) {
        return ResponseEntity.ok(
                statusService.changeStatus(id, request, authService.requireUser()));
    }

    /** Full status history of a visible parcel, oldest first. */
    @GetMapping("/{id}/history")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<List<StatusHistoryResponse>> getHistory(
            @PathVariable UUID id) {
        return ResponseEntity.ok(statusService.getHistory(id, authService.requireUser()));
    }
}
