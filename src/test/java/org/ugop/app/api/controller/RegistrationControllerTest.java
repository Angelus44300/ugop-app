package org.ugop.app.api.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.ugop.app.api.dto.RegistrationResponse;
import org.ugop.app.application.service.RegistrationService;
import org.ugop.app.infrastructure.persistence.RegistrationStatus;

import java.time.Instant;
import java.util.List;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(RegistrationController.class)
@AutoConfigureMockMvc(addFilters = false)
class RegistrationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private RegistrationService registrationService;

    @Test
    void createsRegistration() throws Exception {
        when(registrationService.createRegistration(org.mockito.ArgumentMatchers.any()))
                .thenReturn(registration());

        mockMvc.perform(post("/api/v1/registrations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"memberId\":1,\"familyId\":2,\"activityId\":3}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(4));
    }

    @Test
    void listsRegistrationsByFamilyAndWithFilters() throws Exception {
        when(registrationService.getRegistrationsByFamily(2L)).thenReturn(List.of(registration()));
        when(registrationService.getAllRegistrations(RegistrationStatus.PENDING, 3L))
                .thenReturn(List.of(registration()));

        mockMvc.perform(get("/api/v1/registrations/family/2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].familyId").value(2));
        mockMvc.perform(get("/api/v1/registrations").param("status", "PENDING").param("activityId", "3"))
                .andExpect(status().isOk());
    }

    @Test
    void updatesStatusAndParentRegistration() throws Exception {
        when(registrationService.updateStatus(4L, RegistrationStatus.VALIDATED)).thenReturn(registration());
        when(registrationService.updateRegistrationByParent(
                org.mockito.ArgumentMatchers.eq(4L), org.mockito.ArgumentMatchers.any())).thenReturn(registration());

        mockMvc.perform(put("/api/v1/registrations/4/status").param("status", "VALIDATED"))
                .andExpect(status().isOk());
        mockMvc.perform(put("/api/v1/registrations/4/parent-update")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"familyId\":2,\"activityId\":3}"))
                .andExpect(status().isOk());
    }

    @Test
    void retrievesRegistrationById() throws Exception {
        when(registrationService.getRegistrationById(4L)).thenReturn(registration());

        mockMvc.perform(get("/api/v1/registrations/4"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(4));
    }

    @Test
    void rejectsRegistrationMissingRequiredIds() throws Exception {
        mockMvc.perform(post("/api/v1/registrations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"memberId\":1}"))
                .andExpect(status().isBadRequest());
    }

    private RegistrationResponse registration() {
        return new RegistrationResponse(4L, 1L, 2L, 3L, "Atelier", "PENDING",
                false, 1, null, Instant.parse("2025-01-01T00:00:00Z"));
    }
}
