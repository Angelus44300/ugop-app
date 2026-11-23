package org.ugop.app.application.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.ugop.app.api.dto.CreateMemberRequest;
import org.ugop.app.api.dto.MemberRequest;
import org.ugop.app.api.dto.MemberResponse;
import org.ugop.app.infrastructure.persistence.FamilyEntity;
import org.ugop.app.infrastructure.persistence.FamilyRepository;
import org.ugop.app.infrastructure.persistence.MemberEntity;
import org.ugop.app.infrastructure.persistence.MemberRepository;
import org.ugop.app.infrastructure.persistence.MembershipStatus;
import org.ugop.app.infrastructure.storage.FileStorageService;
import org.ugop.app.infrastructure.storage.FileStorageService.StoredRegistrationForm;

import java.io.IOException;
import java.util.List;

@Service
@RequiredArgsConstructor
public class MemberService {

    private final MemberRepository memberRepository;
    private final FamilyRepository familyRepository;
    private final FileStorageService fileStorageService;

    @Transactional(readOnly = true)
    public List<MemberResponse> getAllMembers() {
        return memberRepository.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public MemberResponse getMemberById(Long id) {
        MemberEntity entity = memberRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Adhérent non trouvé avec l'ID : " + id));
        return toResponse(entity);
    }

    @Transactional
    public MemberResponse createMember(CreateMemberRequest request, MultipartFile registrationForm)
            throws IOException {
        String registrationFormPath = registrationForm == null
                ? null
                : fileStorageService.storeRegistrationForm(registrationForm);

        try {
            FamilyEntity family = familyRepository.save(FamilyEntity.builder()
                    .familyName(request.lastName())
                    .build());
            MemberEntity member = MemberEntity.builder()
                    .family(family)
                    .firstName(request.firstName())
                    .lastName(request.lastName())
                    .email(request.email())
                    .phone(request.phone())
                    .birthDate(request.birthDate())
                    .sejour(request.sejour())
                    .membershipStatus(MembershipStatus.PENDING)
                    .registrationFormPath(registrationFormPath)
                    .build();
            return toResponse(memberRepository.saveAndFlush(member));
        } catch (RuntimeException exception) {
            if (registrationFormPath != null) {
                try {
                    fileStorageService.deleteRegistrationForm(registrationFormPath);
                } catch (IOException cleanupException) {
                    exception.addSuppressed(cleanupException);
                }
            }
            throw exception;
        }
    }

    @Transactional(readOnly = true)
    public StoredRegistrationForm getRegistrationForm(Long id) throws IOException {
        MemberEntity member = memberRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Adhérent non trouvé avec l'ID : " + id));
        if (member.getRegistrationFormPath() == null) {
            throw new IllegalArgumentException("Aucun formulaire d'inscription n'est enregistré pour cet adhérent.");
        }
        return fileStorageService.loadRegistrationForm(member.getRegistrationFormPath());
    }

    @Transactional
    public MemberResponse validateMember(Long id) {
        MemberEntity member = memberRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Adhérent non trouvé avec l'ID : " + id));
        if (member.getMembershipStatus() == MembershipStatus.PENDING) {
            member.setMembershipStatus(MembershipStatus.ACTIVE);
            memberRepository.save(member);
        }
        return toResponse(member);
    }

    @Transactional
    public MemberResponse updateMember(Long id, MemberRequest request) {
        MemberEntity member = memberRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Adhérent non trouvé avec l'ID : " + id));

        if (request.familyId() != null) {
            FamilyEntity family = familyRepository.findById(request.familyId())
                    .orElseThrow(() -> new IllegalArgumentException("Famille non trouvée avec l'ID : " + request.familyId()));
            member.setFamily(family);
        }

        member.setFirstName(request.firstName());
        member.setLastName(request.lastName());
        member.setEmail(request.email());
        member.setPhone(request.phone());
        member.setBirthDate(request.birthDate());
        if (request.membershipStatus() != null) {
            try {
                member.setMembershipStatus(MembershipStatus.valueOf(request.membershipStatus()));
            } catch (IllegalArgumentException exception) {
                throw new IllegalArgumentException("Statut d'adhésion invalide.", exception);
            }
        }

        return toResponse(memberRepository.save(member));
    }

    @Transactional
    public void deleteMember(Long id) {
        if (!memberRepository.existsById(id)) {
            throw new IllegalArgumentException("Adhérent non trouvé avec l'ID : " + id);
        }
        memberRepository.deleteById(id);
    }

    private MemberResponse toResponse(MemberEntity entity) {
        return new MemberResponse(
                entity.getId(),
                entity.getFamily() != null ? entity.getFamily().getId() : null,
                entity.getFirstName(),
                entity.getLastName(),
                entity.getEmail(),
                entity.getPhone(),
                entity.getBirthDate(),
                entity.isSejour(),
                entity.getMembershipStatus().name(),
                entity.getRegistrationFormPath() == null
                        ? null
                        : "/api/v1/members/" + entity.getId() + "/registration-form",
                entity.getCreatedAt()
        );
    }
}