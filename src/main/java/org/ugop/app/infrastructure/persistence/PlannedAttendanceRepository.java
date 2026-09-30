package org.ugop.app.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface PlannedAttendanceRepository extends JpaRepository<PlannedAttendanceEntity, Long> {
    List<PlannedAttendanceEntity> findByRegistrationId(Long registrationId);
    void deleteByRegistrationId(Long registrationId);
}