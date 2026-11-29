package com.campuscourier.admin.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.campuscourier.admin.service.AdminService;
import com.campuscourier.support.ControllerSliceBase;
import com.campuscourier.support.TestUsers;
import com.campuscourier.user.dto.UserResponse;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

/**
 * HTTP tests for AdminController WITHOUT a database. Everything here
 * requires ADMIN — other roles and anonymous callers are refused.
 */
@WebMvcTest(AdminController.class)
class AdminControllerTest extends ControllerSliceBase {

    @MockitoBean
    private AdminService adminService;

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminListsUsers() throws Exception {
        when(adminService.listUsers())
                .thenReturn(List.of(UserResponse.from(TestUsers.admin())));

        mockMvc.perform(get("/api/admin/users"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].role").value("ADMIN"))
                .andExpect(jsonPath("$[0].passwordHash").doesNotExist());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminCreatesRiderAccount() throws Exception {
        when(adminService.createRiderAccount(any()))
                .thenReturn(UserResponse.from(TestUsers.riderUser()));

        mockMvc.perform(post("/api/admin/riders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fullName": "Yaw Mensah", "phoneNumber": "0244123456",
                                 "email": "rider@example.com", "password": "riderpass123"}"""))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.role").value("RIDER"));

        verify(adminService).createRiderAccount(any());
    }

    @Test
    @WithMockUser(roles = "CUSTOMER")
    void customerCannotUseAdminEndpoints() throws Exception {
        mockMvc.perform(get("/api/admin/users"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        // A VALID body: @Valid runs before the role check, so only a
        // well-formed request proves the 403 comes from authorization.
        mockMvc.perform(post("/api/admin/riders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fullName": "Yaw Mensah", "phoneNumber": "0244123456",
                                 "email": "rider@example.com", "password": "riderpass123"}"""))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "RIDER")
    void riderCannotUseAdminEndpoints() throws Exception {
        mockMvc.perform(get("/api/admin/users"))
                .andExpect(status().isForbidden());
    }

    @Test
    void anonymousCannotUseAdminEndpoints() throws Exception {
        mockMvc.perform(get("/api/admin/users"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/admin/riders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isUnauthorized());
    }
}
