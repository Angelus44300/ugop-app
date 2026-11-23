package org.ugop.app.application.service;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.ugop.app.api.dto.CreateMemberRequest;
import org.ugop.app.api.dto.MemberResponse;
import org.ugop.app.infrastructure.persistence.FamilyEntity;
import org.ugop.app.infrastructure.persistence.FamilyRepository;
import org.ugop.app.infrastructure.persistence.MemberEntity;
import org.ugop.app.infrastructure.persistence.MemberRepository;
import org.ugop.app.infrastructure.persistence.MembershipStatus;
import org.ugop.app.infrastructure.storage.FileStorageService;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentCaptor.forClass;

class MemberServiceTest {

    @Test
    void createsMemberWithServerAssignedFamilyPendingStatusAndStayValue() throws Exception {
        MemberRepository memberRepository = mock(MemberRepository.class);
        FamilyRepository familyRepository = mock(FamilyRepository.class);
        FileStorageService fileStorageService = mock(FileStorageService.class);
        MemberService memberService = new MemberService(memberRepository, familyRepository, fileStorageService);
        FamilyEntity family = FamilyEntity.builder().id(9L).familyName("Lovelace").build();
        MockMultipartFile registrationForm = new MockMultipartFile(
                "registrationForm", "form.pdf", "application/pdf", "%PDF-1.7".getBytes());
        when(familyRepository.save(any(FamilyEntity.class))).thenReturn(family);
        when(fileStorageService.storeRegistrationForm(registrationForm)).thenReturn(
                "550e8400-e29b-41d4-a716-446655440000.pdf");
        when(memberRepository.saveAndFlush(any(MemberEntity.class))).thenAnswer(invocation -> {
            MemberEntity member = invocation.getArgument(0);
            member.setId(1L);
            member.setCreatedAt(Instant.parse("2026-01-01T00:00:00Z"));
            return member;
        });

        CreateMemberRequest request = new CreateMemberRequest(
                "Ada",
                "Lovelace",
                "ada@example.com",
                "0612345678",
                LocalDate.of(1990, 1, 1),
                true
        );

        MemberResponse response = memberService.createMember(request, registrationForm);

        assertThat(response.familyId()).isEqualTo(9L);
        assertThat(response.sejour()).isTrue();
        assertThat(response.membershipStatus()).isEqualTo("PENDING");
        assertThat(response.registrationFormUrl()).isEqualTo("/api/v1/members/1/registration-form");
        var familyCaptor = forClass(FamilyEntity.class);
        var memberCaptor = forClass(MemberEntity.class);
        verify(familyRepository).save(familyCaptor.capture());
        verify(memberRepository).saveAndFlush(memberCaptor.capture());
        verify(fileStorageService).storeRegistrationForm(eq(registrationForm));
        assertThat(familyCaptor.getValue().getFamilyName()).isEqualTo("Lovelace");
        assertThat(memberCaptor.getValue().getRegistrationFormPath())
                .isEqualTo("550e8400-e29b-41d4-a716-446655440000.pdf");
    }

    @Test
    void validatesPendingMemberAndIsIdempotentWhenRepeated() {
        MemberRepository memberRepository = mock(MemberRepository.class);
        MemberService memberService = new MemberService(
                memberRepository, mock(FamilyRepository.class), mock(FileStorageService.class));
        MemberEntity member = MemberEntity.builder()
                .id(1L)
                .firstName("Ada")
                .lastName("Lovelace")
                .email("ada@example.com")
                .membershipStatus(MembershipStatus.PENDING)
                .createdAt(Instant.parse("2026-01-01T00:00:00Z"))
                .build();
        when(memberRepository.findById(1L)).thenReturn(Optional.of(member));
        when(memberRepository.save(member)).thenReturn(member);

        MemberResponse firstValidation = memberService.validateMember(1L);
        MemberResponse repeatedValidation = memberService.validateMember(1L);

        assertThat(firstValidation.membershipStatus()).isEqualTo("ACTIVE");
        assertThat(repeatedValidation.membershipStatus()).isEqualTo("ACTIVE");
        org.mockito.Mockito.verify(memberRepository).save(member);
    }
}
