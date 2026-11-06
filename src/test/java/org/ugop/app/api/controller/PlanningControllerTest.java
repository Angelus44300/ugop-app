package org.ugop.app.api.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.ugop.app.api.dto.PlannedAttendanceDTO;
import org.ugop.app.api.dto.PlanningStatusResponse;
import org.ugop.app.application.service.PlanningService;

import java.time.LocalDate;
import java.util.List;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(PlanningController.class)
@AutoConfigureMockMvc(addFilters = false)
class PlanningControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private PlanningService planningService;

    @Test
    void getsPlanningStatus() throws Exception {
        when(planningService.getPlanningStatus(3L)).thenReturn(
                new PlanningStatusResponse(3L, "Accueil", "VACATION", true, "Editable",
                        List.of(new PlannedAttendanceDTO(LocalDate.of(2026, 8, 1), true))));

        mockMvc.perform(get("/api/v1/plannings/registration/3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.registrationId").value(3))
                .andExpect(jsonPath("$.attendances[0].present").value(true));
    }

    @Test
    void savesAttendances() throws Exception {
        mockMvc.perform(post("/api/v1/plannings/registration/3")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("[{\"date\":\"2026-08-01\",\"present\":true}]"))
                .andExpect(status().isOk());

        verify(planningService).saveAttendances(3L,
                List.of(new PlannedAttendanceDTO(LocalDate.of(2026, 8, 1), true)));
    }

    @Test
    void rejectsAttendanceWithoutDate() throws Exception {
        mockMvc.perform(post("/api/v1/plannings/registration/3")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("[{\"present\":true}]"))
                .andExpect(status().isBadRequest());
    }
}
