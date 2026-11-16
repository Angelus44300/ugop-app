package org.ugop.app.api.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.ugop.app.application.service.ActivityService;
import org.ugop.app.infrastructure.security.SecurityConfig;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ActivityController.class)
@AutoConfigureMockMvc
@Import(SecurityConfig.class)
class ActivityControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ActivityService activityService;

    @Test
    @WithMockUser(roles = "PARENT")
    void parentCanBrowseButCannotCreateOrPublishActivities() throws Exception {
        when(activityService.searchActivities(null, null, null, null, true)).thenReturn(List.of());

        mockMvc.perform(options("/api/v1/activities")
                        .header("Origin", "https://ugop.example")
                        .header("Access-Control-Request-Method", "GET"))
                .andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers
                        .header().string("Access-Control-Allow-Origin", "*"));
        mockMvc.perform(get("/api/v1/activities"))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/activities")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validActivityRequest()))
                .andExpect(status().isForbidden());
        mockMvc.perform(patch("/api/v1/activities/1/publish"))
                .andExpect(status().isForbidden());

        verify(activityService).searchActivities(null, null, null, null, true);
    }

    @Test
    @WithMockUser(roles = "RESPONSABLE")
    void responsableCanCreateAndPublishActivity() throws Exception {
        mockMvc.perform(post("/api/v1/activities")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validActivityRequest()))
                .andExpect(status().isCreated());

        mockMvc.perform(patch("/api/v1/activities/1/publish"))
                .andExpect(status().isOk());

        verify(activityService).createActivity(any());
        verify(activityService).publishActivity(1L);
    }

    @Test
    @WithMockUser(roles = "ANIMATEUR")
    void animateurCanConsultAndRecordAttendanceButCannotCancelActivity() throws Exception {
        when(activityService.recordSessionAttendances(eq(1L), anyList())).thenReturn(null);

        mockMvc.perform(get("/api/v1/activities/sessions/1/attendance"))
                .andExpect(status().isOk());
        mockMvc.perform(put("/api/v1/activities/sessions/1/attendance")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("[{\"childId\":10,\"isPresent\":true}]"))
                .andExpect(status().isOk());
        mockMvc.perform(patch("/api/v1/activities/1/cancel")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"Annulation\"}"))
                .andExpect(status().isForbidden());

        verify(activityService).getSessionAttendanceList(1L);
        verify(activityService).recordSessionAttendances(eq(1L), anyList());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminCanCancelWithReasonButBlankReasonIsRejected() throws Exception {
        mockMvc.perform(patch("/api/v1/activities/1/cancel")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"Fermeture exceptionnelle\"}"))
                .andExpect(status().isOk());

        mockMvc.perform(patch("/api/v1/activities/1/cancel")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"  \"}"))
                .andExpect(status().isBadRequest());

        verify(activityService).cancelActivity(1L, "Fermeture exceptionnelle");
    }

    private String validActivityRequest() {
        return """
                {
                  "title": "Atelier du mercredi",
                  "description": "Activité pour les enfants",
                  "type": "ATELIER_MERCREDI",
                  "minAge": 6,
                  "maxAge": 16,
                  "maxCapacity": 20
                }
                """;
    }
}
