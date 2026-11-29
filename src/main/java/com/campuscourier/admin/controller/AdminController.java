package com.campuscourier.admin.controller;

import com.campuscourier.admin.dto.CreateRiderAccountRequest;
import com.campuscourier.admin.service.AdminService;
import com.campuscourier.user.dto.UserResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Administration API. Every endpoint requires ADMIN — enforced here at
 * the HTTP layer; there is no public path to these operations.
 */
@Tag(name = "Admin", description = "User management and the trusted rider-provisioning process. ADMIN role required for everything here.")
@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final AdminService adminService;

    public AdminController(AdminService adminService) {
        this.adminService = adminService;
    }

    /** List all login accounts (safe DTOs — never password hashes). */
    @Operation(summary = "List users (ADMIN)",
            description = "All login accounts as safe DTOs (no password hashes).")
    @GetMapping("/users")
    public ResponseEntity<List<UserResponse>> listUsers() {
        return ResponseEntity.ok(adminService.listUsers());
    }

    /**
     * Provision a rider: creates the RIDER login + dispatch profile
     * (or links an existing profile), atomically.
     */
    @Operation(summary = "Provision a rider login (ADMIN)",
            description = "Creates a RIDER login and links it to a dispatch profile (new or existing). 201, 400, 404 for unknown profile id, 409 for duplicates/already-linked.")
    @PostMapping("/riders")
    public ResponseEntity<UserResponse> createRiderAccount(
            @Valid @RequestBody CreateRiderAccountRequest request) {
        UserResponse created = adminService.createRiderAccount(request);
        return ResponseEntity
                .created(URI.create("/api/admin/users/" + created.getId()))
                .body(created);
    }
}
