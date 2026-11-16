package org.ugop.app.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SessionAttendanceRepository extends JpaRepository<SessionAttendance, Long> {

    List<SessionAttendance> findBySessionId(Long sessionId);

    List<SessionAttendance> findBySessionIdOrderByIdAsc(Long sessionId);

    boolean existsBySessionIdAndChildId(Long sessionId, Long childId);

    Optional<SessionAttendance> findBySessionIdAndChildId(Long sessionId, Long childId);

    Optional<SessionAttendance> findBySessionIdAndChildIdAndAttendanceContext(
            Long sessionId,
            Long childId,
            AttendanceContext attendanceContext);
}
