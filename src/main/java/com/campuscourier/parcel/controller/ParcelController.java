package com.campuscourier.parcel.controller;

import com.campuscourier.parcel.dto.CreateParcelRequest;
import com.campuscourier.parcel.dto.ParcelResponse;
import com.campuscourier.parcel.dto.StatusHistoryResponse;
import com.campuscourier.parcel.dto.TrackingResponse;
import com.campuscourier.parcel.dto.UpdateParcelRequest;
import com.campuscourier.parcel.dto.UpdateParcelStatusRequest;
import com.campuscourier.parcel.service.ParcelService;
import com.campuscourier.parcel.service.ParcelStatusService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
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
 * delegates to a service, and shapes the HTTP response. No fee math,
 * no entity construction, no database calls happen here.
 */
@RestController
@RequestMapping("/api/parcels")
public class ParcelController {

    private final ParcelService parcelService;
    private final ParcelStatusService statusService;

    public ParcelController(ParcelService parcelService, ParcelStatusService statusService) {
        this.parcelService = parcelService;
        this.statusService = statusService;
    }

    /** Register a parcel → 201 Created + Location header + body. */
    @PostMapping
    public ResponseEntity<ParcelResponse> create(@Valid @RequestBody CreateParcelRequest request) {
        ParcelResponse created = parcelService.create(request);
        return ResponseEntity
                .created(URI.create("/api/parcels/" + created.getId()))
                .body(created);
    }

    /** List every parcel (tracking dashboard). */
    @GetMapping
    public ResponseEntity<List<ParcelResponse>> findAll() {
        return ResponseEntity.ok(parcelService.findAll());
    }

    /** Get one parcel by its UUID. A malformed UUID returns 400. */
    @GetMapping("/{id}")
    public ResponseEntity<ParcelResponse> findById(@PathVariable UUID id) {
        return ResponseEntity.ok(parcelService.findById(id));
    }

    /** Track by the CC-XXXXXXXX code: parcel + rider + full history. */
    @GetMapping("/track/{trackingId}")
    public ResponseEntity<TrackingResponse> track(@PathVariable String trackingId) {
        return ResponseEntity.ok(statusService.trackByTrackingId(trackingId));
    }

    /** Replace the editable delivery details of a parcel. */
    @PutMapping("/{id}")
    public ResponseEntity<ParcelResponse> update(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateParcelRequest request) {
        return ResponseEntity.ok(parcelService.update(id, request));
    }

    /** Delete a parcel → 204 No Content (empty body). */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        parcelService.delete(id);
        return ResponseEntity.noContent().build();
    }

    /**
     * Dispatch: assign an available rider to a PENDING parcel.
     * Parcel → ASSIGNED, rider → unavailable, atomically (see service).
     * Misuse returns 404 (unknown parcel/rider) or 409 (busy rider,
     * non-PENDING parcel) — never a half-written assignment.
     */
    @PostMapping("/{parcelId}/assign/{riderId}")
    public ResponseEntity<ParcelResponse> assignRider(
            @PathVariable UUID parcelId,
            @PathVariable UUID riderId) {
        return ResponseEntity.ok(parcelService.assignRider(parcelId, riderId));
    }

    /**
     * Advance (or cancel) a parcel after validating the transition.
     * PENDING → ASSIGNED is refused here — assignment needs a rider
     * (use the endpoint above). Terminal states free the rider when
     * they have no other active parcel.
     */
    @PatchMapping("/{id}/status")
    public ResponseEntity<ParcelResponse> changeStatus(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateParcelStatusRequest request) {
        return ResponseEntity.ok(statusService.changeStatus(id, request));
    }

    /** Full status history of one parcel, oldest first. */
    @GetMapping("/{id}/history")
    public ResponseEntity<List<StatusHistoryResponse>> getHistory(
            @PathVariable UUID id) {
        return ResponseEntity.ok(statusService.getHistory(id));
    }
}
