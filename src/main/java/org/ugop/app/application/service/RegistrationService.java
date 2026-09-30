package org.ugop.app.application.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.ugop.app.api.dto.*;
import org.ugop.app.infrastructure.persistence.*;

import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class RegistrationService {

    private final RegistrationRepository registrationRepository;
    private final ActivityRepository activityRepository;
    private final MemberRepository memberRepository;
    private final FamilyRepository familyRepository;

    @Transactional
    public RegistrationResponse createRegistration(RegistrationRequest request, String currentUserRole) {
        ActivityEntity activity = activityRepository.findById(request.activityId())
                .orElseThrow(() -> new IllegalArgumentException("Activité non trouvée"));

        // Règle 1: Vérification de la date limite d'inscription
        if (LocalDate.now().isAfter(activity.getRegistrationDeadline())) {
            throw new IllegalArgumentException("La date limite d'inscription pour cette activité est dépassée.");
        }

        FamilyEntity family = familyRepository.findById(request.familyId())
                .orElseThrow(() -> new IllegalArgumentException("Famille non trouvée"));

        // Règle 2: Condition spécifique "Café des parents" -> nécessite adhésion familiale valide
        if ("PARENT_CAFE".equals(activity.getType())) {
            if (request.childrenCount() == null || request.childrenCount() < 0) {
                throw new IllegalArgumentException("Veuillez renseigner le nombre d'enfants accompagnants pour le Café des parents.");
            }
        }

        MemberEntity member = null;
        if (request.memberId() != null) {
            member = memberRepository.findById(request.memberId())
                    .orElseThrow(() -> new IllegalArgumentException("Enfant non trouvé"));
        }

        // Règle 3: Si la capacité max est atteinte, mise en attente (PENDING)
        long currentCount = registrationRepository.countByActivityIdAndStatus(activity.getId(), RegistrationStatus.VALIDATED);
        RegistrationStatus initialStatus = (currentCount >= activity.getCapacity()) ? RegistrationStatus.PENDING : RegistrationStatus.PENDING;

        RegistrationEntity registration = RegistrationEntity.builder()
                .member(member)
                .family(family)
                .activity(activity)
                .status(initialStatus)
                .willParticipateStay(request.willParticipateStay())
                .childrenCount(request.childrenCount()).documentUrl(request.documentUrl())
                .build();

        return toResponse(registrationRepository.save(registration));
    }

    @Transactional
    public RegistrationResponse updateStatus(Long registrationId, RegistrationStatus newStatus) {
        RegistrationEntity registration = registrationRepository.findById(registrationId)
                .orElseThrow(() -> new IllegalArgumentException("Inscription non trouvée"));

        registration.setStatus(newStatus);
        return toResponse(registrationRepository.save(registration));
    }

    @Transactional
    public RegistrationResponse updateRegistrationByParent(Long registrationId, RegistrationRequest request) {
        RegistrationEntity registration = registrationRepository.findById(registrationId)
                .orElseThrow(() -> new IllegalArgumentException("Inscription non trouvée"));

        // Règle 4: Le parent ne peut modifier son inscription QUE si elle est encore PENDING (non validée)
        if (registration.getStatus() != RegistrationStatus.PENDING) {
            throw new IllegalArgumentException("Vous ne pouvez plus modifier une inscription déjà validée ou refusée. Contactez un administrateur.");
        }

        registration.setWillParticipateStay(request.willParticipateStay());
        if (request.childrenCount() != null) {
            registration.setChildrenCount(request.childrenCount());
        }

        return toResponse(registrationRepository.save(registration));
    }

    @Transactional(readOnly = true)
    public List<RegistrationResponse> getRegistrationsByFamily(Long familyId) {
        return registrationRepository.findByFamilyId(familyId).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<RegistrationResponse> getAllRegistrations(RegistrationStatus status, Long activityId) {
        return registrationRepository.findAll().stream()
                .filter(r -> status == null || r.getStatus() == status)
                .filter(r -> activityId == null || r.getActivity().getId().equals(activityId))
                .map(this::toResponse)
                .toList();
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

    @Transactional(readOnly = true)
    public RegistrationResponse getRegistrationById(Long id) {
        RegistrationEntity registration = registrationRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Inscription non trouvée"));
        return toResponse(registration);
    }

    @Transactional
    public RegistrationResponse validateLeisureCenterRegistration(Long registrationId) {
        RegistrationEntity registration = registrationRepository.findById(registrationId)
                .orElseThrow(() -> new IllegalArgumentException("Inscription non trouvée"));

        ActivityEntity activity = registration.getActivity();

        // Compter uniquement les inscriptions validées
        long validatedCount = registrationRepository.countByActivityIdAndStatus(activity.getId(), RegistrationStatus.VALIDATED);

        // Règle du diagramme : contrôle de la capacité disponible
        if (validatedCount >= activity.getCapacity()) {
            registration.setStatus(RegistrationStatus.PENDING);
            registrationRepository.save(registration);
            throw new IllegalStateException("L'activité est complète, l'inscription est maintenue en liste d'attente.");
        }

        registration.setStatus(RegistrationStatus.VALIDATED);
        return toResponse(registrationRepository.save(registration));
    }
}