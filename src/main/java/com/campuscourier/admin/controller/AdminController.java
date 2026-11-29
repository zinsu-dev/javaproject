package com.campuscourier.admin.controller;

import com.campuscourier.admin.dto.CreateRiderAccountRequest;
import com.campuscourier.admin.service.AdminService;
import com.campuscourier.user.dto.UserResponse;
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
@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final AdminService adminService;

    public AdminController(AdminService adminService) {
        this.adminService = adminService;
    }

    /** List all login accounts (safe DTOs — never password hashes). */
    @GetMapping("/users")
    public ResponseEntity<List<UserResponse>> listUsers() {
        return ResponseEntity.ok(adminService.listUsers());
    }

    /**
     * Provision a rider: creates the RIDER login + dispatch profile
     * (or links an existing profile), atomically.
     */
    @PostMapping("/riders")
    public ResponseEntity<UserResponse> createRiderAccount(
            @Valid @RequestBody CreateRiderAccountRequest request) {
        UserResponse created = adminService.createRiderAccount(request);
        return ResponseEntity
                .created(URI.create("/api/admin/users/" + created.getId()))
                .body(created);
    }
}
