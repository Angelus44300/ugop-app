package org.ugop.app.api.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.ugop.app.api.dto.AuthResponse;
import org.ugop.app.api.dto.UserResponse;
import org.ugop.app.application.service.AuthService;
import org.ugop.app.infrastructure.persistence.Role;

import java.time.Instant;
import java.util.List;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AuthController.class)
@AutoConfigureMockMvc(addFilters = false)
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private AuthService authService;

    @Test
    void loginReturnsToken() throws Exception {
        when(authService.login(org.mockito.ArgumentMatchers.any()))
                .thenReturn(new AuthResponse("jwt", "user@example.com", "Ada", "Lovelace", "ADMIN"));

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"user@example.com\",\"password\":\"password\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("jwt"));
    }

    @Test
    void logoutReturnsNoContent() throws Exception {
        mockMvc.perform(post("/api/v1/auth/logout"))
                .andExpect(status().isNoContent());
    }

    @Test
    void collaboratorCanBeCreated() throws Exception {
        mockMvc.perform(post("/api/v1/auth/collaborators")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"staff@example.com\",\"firstName\":\"Ada\",\"lastName\":\"Lovelace\"}"))
                .andExpect(status().isCreated());

        verify(authService).createCollaborator(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void registrationAndPasswordEndpointsDelegateToService() throws Exception {
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"user@example.com\",\"password\":\"Strong1!x\",\"firstName\":\"Ada\",\"lastName\":\"Lovelace\",\"phone\":\"0612345678\"}"))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/api/v1/auth/set-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"token\":\"token\",\"password\":\"Strong1!x\"}"))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/auth/reset-password-confirm")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"token\":\"token\",\"password\":\"Strong1!x\"}"))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/auth/forgot-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"user@example.com\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void administratorsCanFilterUsersAndToggleStatus() throws Exception {
        when(authService.getAllUsers(Role.ADMIN, true))
                .thenReturn(List.of(new UserResponse(1L, "admin@example.com", "Ada", "Lovelace",
                        "ADMIN", true, Instant.parse("2025-01-01T00:00:00Z"))));

        mockMvc.perform(get("/api/v1/auth/users")
                        .param("role", "ADMIN")
                        .param("enabled", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].email").value("admin@example.com"));
        mockMvc.perform(patch("/api/v1/auth/users/1/status").param("enabled", "false"))
                .andExpect(status().isOk());

        verify(authService).toggleUserStatus(1L, false);
    }

    @Test
    void loginRejectsInvalidRequest() throws Exception {
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"not-an-email\",\"password\":\"\"}"))
                .andExpect(status().isBadRequest());
    }
}
