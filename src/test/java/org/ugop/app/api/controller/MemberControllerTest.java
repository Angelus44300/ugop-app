package org.ugop.app.api.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.ugop.app.api.dto.MemberResponse;
import org.ugop.app.application.service.MemberService;
import org.ugop.app.infrastructure.security.JwtAuthenticationFilter;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(MemberController.class)
@AutoConfigureMockMvc(addFilters = false)
class MemberControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private MemberService memberService;

    @MockBean
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    @Test
    void listsMembersAndFindsMemberById() throws Exception {
        MemberResponse member = member();
        when(memberService.getAllMembers()).thenReturn(List.of(member));
        when(memberService.getMemberById(1L)).thenReturn(member);

        mockMvc.perform(get("/api/v1/members"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].firstName").value("Ada"));
        mockMvc.perform(get("/api/v1/members/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    void createsAndUpdatesMember() throws Exception {
        when(memberService.createMember(
                org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.isNull())).thenReturn(member());
        when(memberService.updateMember(org.mockito.ArgumentMatchers.eq(1L), org.mockito.ArgumentMatchers.any()))
                .thenReturn(member());
        String createRequest = "{\"firstName\":\"Ada\",\"lastName\":\"Lovelace\",\"email\":\"ada@example.com\"}";
        String updateRequest = "{\"familyId\":2,\"firstName\":\"Ada\",\"lastName\":\"Lovelace\","
                + "\"email\":\"ada@example.com\",\"membershipStatus\":\"ACTIVE\"}";
        MockMultipartFile memberPart = new MockMultipartFile(
                "member", "", MediaType.APPLICATION_JSON_VALUE, createRequest.getBytes());

        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .multipart("/api/v1/members").file(memberPart))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.sejour").value(false));
        mockMvc.perform(put("/api/v1/members/1").contentType(MediaType.APPLICATION_JSON).content(updateRequest))
                .andExpect(status().isOk());
    }

    @Test
    void deletesMember() throws Exception {
        mockMvc.perform(delete("/api/v1/members/1"))
                .andExpect(status().isNoContent());

        verify(memberService).deleteMember(1L);
    }

    @Test
    void validatesMember() throws Exception {
        when(memberService.validateMember(1L)).thenReturn(new MemberResponse(
                1L, 2L, "Ada", "Lovelace", "ada@example.com",
                "0612345678", LocalDate.of(1990, 1, 1), false, "ACTIVE", null,
                Instant.parse("2025-01-01T00:00:00Z")));

        mockMvc.perform(patch("/api/v1/members/1/validate"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.membershipStatus").value("ACTIVE"));

        verify(memberService).validateMember(1L);
    }

    @Test
    void rejectsMemberWithBlankName() throws Exception {
        MockMultipartFile memberPart = new MockMultipartFile(
                "member", "", MediaType.APPLICATION_JSON_VALUE,
                "{\"firstName\":\" \",\"lastName\":\"Lovelace\"}".getBytes());
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .multipart("/api/v1/members").file(memberPart))
                .andExpect(status().isBadRequest());
    }

    private MemberResponse member() {
        return new MemberResponse(1L, 2L, "Ada", "Lovelace", "ada@example.com",
                "0612345678", LocalDate.of(1990, 1, 1), false, "PENDING", null,
                Instant.parse("2025-01-01T00:00:00Z"));
    }
}
