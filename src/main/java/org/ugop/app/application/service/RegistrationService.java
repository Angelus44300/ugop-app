package org.ugop.app.application.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.ugop.app.api.dto.*;
import org.ugop.app.infrastructure.persistence.*;

import java.util.List;

@Service
@RequiredArgsConstructor
public class RegistrationService {

    private final RegistrationRepository registrationRepository;
    private final LegacyActivityRepository activityRepository;
    private final MemberRepository memberRepository;
    private final FamilyRepository familyRepository;
    private final PlanningService planningService;
    private final NotificationService notificationService;

    @Transactional
    public RegistrationResponse createRegistration(RegistrationRequest request) {
        FamilyEntity family = familyRepository.findById(request.familyId())
                .orElseThrow(() -> new IllegalArgumentException("Famille non trouvée"));

        ActivityEntity activity = activityRepository.findById(request.activityId())
                .orElseThrow(() -> new IllegalArgumentException("Activité non trouvée"));

        MemberEntity member = null;
        if (request.memberId() != null) {
            member = memberRepository.findById(request.memberId())
                    .orElseThrow(() -> new IllegalArgumentException("Membre non trouvé"));
        }

        RegistrationEntity registration = RegistrationEntity.builder()
                .member(member)
                .family(family)
                .activity(activity)
                .status(RegistrationStatus.PENDING)
                .willParticipateStay(request.willParticipateStay())
                .childrenCount(request.childrenCount())
                .documentUrl(request.documentUrl())
                .build();

        return toResponse(registrationRepository.save(registration));
    }

    @Transactional(readOnly = true)
    public List<RegistrationResponse> getAllRegistrations(RegistrationStatus status, Long activityId) {
        return registrationRepository.findAll().stream()
                .filter(r -> status == null || r.getStatus() == status)
                .filter(r -> activityId == null || r.getActivity().getId().equals(activityId))
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public RegistrationResponse getRegistrationById(Long id) {
        RegistrationEntity registration = registrationRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Inscription non trouvée"));
        return toResponse(registration);
    }

    @Transactional(readOnly = true)
    public List<RegistrationResponse> getRegistrationsByFamily(Long familyId) {
        return registrationRepository.findByFamilyId(familyId).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public RegistrationResponse updateStatus(Long registrationId, RegistrationStatus newStatus) {
        RegistrationEntity registration = registrationRepository.findById(registrationId)
                .orElseThrow(() -> new IllegalArgumentException("Inscription non trouvée"));

        registration.setStatus(newStatus);
        RegistrationEntity saved = registrationRepository.save(registration);

        if (newStatus == RegistrationStatus.VALIDATED) {
            planningService.initializePlanningForRegistration(saved);
            notificationService.sendAttendanceReminder(saved);
        }

        return toResponse(saved);
    }

    @Transactional
    public RegistrationResponse updateRegistrationByParent(Long registrationId, RegistrationRequest request) {
        RegistrationEntity registration = registrationRepository.findById(registrationId)
                .orElseThrow(() -> new IllegalArgumentException("Inscription non trouvée"));

        if (registration.getStatus() != RegistrationStatus.PENDING) {
            throw new IllegalArgumentException("Vous ne pouvez plus modifier une inscription déjà validée ou refusée.");
        }

        registration.setWillParticipateStay(request.willParticipateStay());
        if (request.childrenCount() != null) {
            registration.setChildrenCount(request.childrenCount());
        }
        if (request.documentUrl() != null) {
            registration.setDocumentUrl(request.documentUrl());
        }

        return toResponse(registrationRepository.save(registration));
    }

    private RegistrationResponse toResponse(RegistrationEntity entity) {
        return new RegistrationResponse(
                entity.getId(),
                entity.getMember() != null ? entity.getMember().getId() : null,
                entity.getFamily().getId(),
                entity.getActivity().getId(),
                entity.getActivity().getTitle(),
                entity.getStatus().name(),
                entity.getWillParticipateStay(),
                entity.getChildrenCount(),
                entity.getDocumentUrl(),
                entity.getCreatedAt()
        );
    }
}