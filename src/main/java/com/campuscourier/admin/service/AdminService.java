package com.campuscourier.admin.service;

import com.campuscourier.admin.dto.CreateRiderAccountRequest;
import com.campuscourier.common.exception.ConflictException;
import com.campuscourier.common.exception.ResourceNotFoundException;
import com.campuscourier.rider.model.DispatchRider;
import com.campuscourier.rider.repository.DispatchRiderRepository;
import com.campuscourier.user.dto.UserResponse;
import com.campuscourier.user.model.User;
import com.campuscourier.user.model.UserRole;
import com.campuscourier.user.repository.UserRepository;
import java.util.List;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Trusted administrative process: user management lives here, behind
 * ADMIN-only endpoints. The public register flow (AuthService) can only
 * ever create CUSTOMERs — elevation happens exclusively through code
 * paths in this class (or the local-dev bootstrap).
 */
@Service
public class AdminService {

    private final UserRepository userRepository;
    private final DispatchRiderRepository riderRepository;
    private final PasswordEncoder passwordEncoder;

    public AdminService(UserRepository userRepository,
                        DispatchRiderRepository riderRepository,
                        PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.riderRepository = riderRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public List<UserResponse> listUsers() {
        return userRepository.findAll().stream().map(UserResponse::from).toList();
    }

    /**
     * Creates a RIDER login and links it to a dispatch profile — either a
     * brand-new profile or an existing unlinked one (dispatchRiderId).
     * One transaction: a failed link never leaves a half-created login.
     */
    @Transactional
    public UserResponse createRiderAccount(CreateRiderAccountRequest request) {
        String email = request.getEmail().trim().toLowerCase();
        if (userRepository.existsByEmail(email)) {
            throw new ConflictException("An account with this email already exists.");
        }

        DispatchRider rider;
        if (request.getDispatchRiderId() != null) {
            rider = riderRepository.findById(request.getDispatchRiderId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Rider not found with id: " + request.getDispatchRiderId()));
            if (rider.getUser() != null) {
                throw new ConflictException("Rider profile is already linked to a login.");
            }
        } else {
            rider = new DispatchRider(request.getFullName(), request.getPhoneNumber());
            rider = riderRepository.save(rider);
        }

        User user = new User(request.getFullName().trim(), email,
                passwordEncoder.encode(request.getPassword()), UserRole.RIDER);
        user = userRepository.save(user);

        rider.setUser(user);
        riderRepository.save(rider);
        return UserResponse.from(user);
    }

    /**
     * Local-dev bootstrap: creates the FIRST admin from environment
     * variables (ADMIN_EMAIL / ADMIN_PASSWORD). No-ops when unset or
     * when an admin already exists — production should provision admins
     * through its own trusted process instead.
     */
    @Transactional
    public boolean bootstrapAdmin(String email, String rawPassword) {
        if (email == null || email.isBlank() || rawPassword == null || rawPassword.isBlank()) {
            return false;
        }
        String normalized = email.trim().toLowerCase();
        if (userRepository.existsByEmail(normalized)) {
            return false;
        }
        boolean adminExists = userRepository.findAll().stream()
                .anyMatch(user -> user.getRole() == UserRole.ADMIN);
        if (adminExists) {
            return false;
        }
        userRepository.save(new User("Administrator", normalized,
                passwordEncoder.encode(rawPassword), UserRole.ADMIN));
        return true;
    }
}
