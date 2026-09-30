package org.ugop.app.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface RegistrationRepository extends JpaRepository<RegistrationEntity, Long> {
    List<RegistrationEntity> findByFamilyId(Long familyId);
    long countByActivityIdAndStatus(Long activityId, RegistrationStatus status);
}