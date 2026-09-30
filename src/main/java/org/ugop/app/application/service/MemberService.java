package org.ugop.app.application.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.ugop.app.api.dto.MemberRequest;
import org.ugop.app.api.dto.MemberResponse;
import org.ugop.app.infrastructure.persistence.FamilyEntity;
import org.ugop.app.infrastructure.persistence.FamilyRepository;
import org.ugop.app.infrastructure.persistence.MemberEntity;
import org.ugop.app.infrastructure.persistence.MemberRepository;

import java.util.List;

@Service
@RequiredArgsConstructor
public class MemberService {

    private final MemberRepository memberRepository;
    private final FamilyRepository familyRepository;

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
    public MemberResponse createMember(MemberRequest request) {
        FamilyEntity family = null;
        if (request.familyId() != null) {
            family = familyRepository.findById(request.familyId())
                    .orElseThrow(() -> new IllegalArgumentException("Famille non trouvée avec l'ID : " + request.familyId()));
        }

        MemberEntity member = MemberEntity.builder()
                .family(family)
                .firstName(request.firstName())
                .lastName(request.lastName())
                .email(request.email())
                .phone(request.phone())
                .birthDate(request.birthDate())
                .membershipStatus(request.membershipStatus() != null ? request.membershipStatus() : "ACTIVE")
                .build();

        return toResponse(memberRepository.save(member));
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
            member.setMembershipStatus(request.membershipStatus());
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
                entity.getMembershipStatus(),
                entity.getCreatedAt()
        );
    }
}