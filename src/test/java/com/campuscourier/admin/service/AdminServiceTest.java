package com.campuscourier.admin.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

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
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * AdminService tests WITHOUT Spring or a database.
 */
@ExtendWith(MockitoExtension.class)
class AdminServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private DispatchRiderRepository riderRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    private AdminService adminService;

    @BeforeEach
    void setUp() {
        adminService = new AdminService(userRepository, riderRepository, passwordEncoder);
    }

    private static CreateRiderAccountRequest riderAccount() {
        CreateRiderAccountRequest request = new CreateRiderAccountRequest();
        request.setFullName("Yaw Mensah");
        request.setPhoneNumber("0244123456");
        request.setEmail("Rider@Example.com");
        request.setPassword("riderpass123");
        return request;
    }

    @Test
    void createRiderAccountCreatesProfileAndLinkedLogin() {
        when(userRepository.existsByEmail("rider@example.com")).thenReturn(false);
        when(passwordEncoder.encode("riderpass123")).thenReturn("bcrypt-hash");
        when(riderRepository.save(any(DispatchRider.class)))
                .thenAnswer(i -> i.getArgument(0));
        when(userRepository.save(any(User.class)))
                .thenAnswer(i -> i.getArgument(0));

        UserResponse response = adminService.createRiderAccount(riderAccount());

        // Login is RIDER, email normalized, password hashed.
        ArgumentCaptor<User> user =
                ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(user.capture());
        assertEquals(UserRole.RIDER, user.getValue().getRole());
        assertEquals("rider@example.com", user.getValue().getEmail());
        assertEquals("bcrypt-hash", user.getValue().getPasswordHash());
        // Profile saved twice (create + link), response carries the login.
        verify(riderRepository, times(2)).save(any(DispatchRider.class));
        assertEquals(UserRole.RIDER, response.getRole());
    }

    @Test
    void createRiderAccountRejectsDuplicateEmail() {
        when(userRepository.existsByEmail("rider@example.com")).thenReturn(true);

        assertThrows(ConflictException.class,
                () -> adminService.createRiderAccount(riderAccount()));
        verify(userRepository, never()).save(any());
        verify(riderRepository, never()).save(any());
    }

    @Test
    void createRiderAccountRejectsLinkedProfile() {
        DispatchRider linked = new DispatchRider("Yaw", "0244123456");
        linked.setUser(new User(
                "X", "x@y.z", "h", UserRole.RIDER));
        when(userRepository.existsByEmail("rider@example.com")).thenReturn(false);
        when(riderRepository.findById(any())).thenReturn(Optional.of(linked));
        CreateRiderAccountRequest request = riderAccount();
        request.setDispatchRiderId(UUID.randomUUID());

        assertThrows(ConflictException.class, () -> adminService.createRiderAccount(request));
    }

    @Test
    void createRiderAccountRejectsUnknownProfileId() {
        when(userRepository.existsByEmail("rider@example.com")).thenReturn(false);
        when(riderRepository.findById(any())).thenReturn(Optional.empty());
        CreateRiderAccountRequest request = riderAccount();
        request.setDispatchRiderId(UUID.randomUUID());

        assertThrows(ResourceNotFoundException.class,
                () -> adminService.createRiderAccount(request));
    }

    @Test
    void bootstrapSkipsWhenUnset() {
        assertFalse(adminService.bootstrapAdmin(null, null));
        assertFalse(adminService.bootstrapAdmin("  ", "secret123"));
        assertFalse(adminService.bootstrapAdmin("admin@x.com", "  "));
        verify(userRepository, never()).save(any());
    }

    @Test
    void bootstrapCreatesFirstAdminOnce() {
        when(userRepository.existsByEmail("admin@example.com")).thenReturn(false);
        when(userRepository.findAll()).thenReturn(List.of());
        when(passwordEncoder.encode("adminpass123")).thenReturn("bcrypt-hash");
        when(userRepository.save(any(User.class)))
                .thenAnswer(i -> i.getArgument(0));

        assertTrue(adminService.bootstrapAdmin("Admin@Example.com", "adminpass123"));

        ArgumentCaptor<User> saved =
                ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(saved.capture());
        assertEquals(UserRole.ADMIN, saved.getValue().getRole());
    }

    @Test
    void bootstrapSkipsWhenAdminExists() {
        User existing =
                new User(
                        "A", "other@example.com", "h", UserRole.ADMIN);
        when(userRepository.existsByEmail("admin@example.com")).thenReturn(false);
        when(userRepository.findAll()).thenReturn(List.of(existing));

        assertFalse(adminService.bootstrapAdmin("admin@example.com", "adminpass123"));
        verify(userRepository, never()).save(any());
    }

    @Test
    void bootstrapSkipsExistingEmail() {
        when(userRepository.existsByEmail("admin@example.com")).thenReturn(true);

        assertFalse(adminService.bootstrapAdmin("admin@example.com", "adminpass123"));
        verify(userRepository, never()).save(any());
    }
}
