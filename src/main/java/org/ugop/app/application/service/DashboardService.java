package org.ugop.app.application.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.ugop.app.api.dto.DashboardStatsDTO;
import org.ugop.app.infrastructure.persistence.*;

import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class DashboardService {

    private final RegistrationRepository registrationRepository;
    private final FamilyRepository familyRepository;
    private final MemberRepository memberRepository;

    @Transactional(readOnly = true)
    public DashboardStatsDTO getGlobalStats() {
        var allRegistrations = registrationRepository.findAll();

        long total = allRegistrations.size();
        long pending = allRegistrations.stream().filter(r -> r.getStatus() == RegistrationStatus.PENDING).count();
        long validated = allRegistrations.stream().filter(r -> r.getStatus() == RegistrationStatus.VALIDATED).count();
        long rejected = allRegistrations.stream().filter(r -> r.getStatus() == RegistrationStatus.REJECTED).count();

        long families = familyRepository.count();
        long members = memberRepository.count();

        Map<String, Long> byType = allRegistrations.stream()
                .collect(Collectors.groupingBy(
                        r -> r.getActivity().getType(),
                        Collectors.counting()
                ));

        return new DashboardStatsDTO(total, pending, validated, rejected, families, members, byType);
    }
}