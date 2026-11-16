package org.ugop.app.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;

public interface ActivitySessionRepository extends JpaRepository<ActivitySession, Long> {

    List<ActivitySession> findByActivityIdAndSessionDate(Long activityId, LocalDate sessionDate);

    @Query("""
            SELECT a
            FROM ActivitySession s
            JOIN s.animatorIds a
            WHERE s.sessionDate = :date
              AND s.startTime < :endTime
              AND s.endTime > :startTime
            """)
    Set<Long> findBusyAnimatorIds(
            @Param("date") LocalDate date,
            @Param("startTime") LocalTime startTime,
            @Param("endTime") LocalTime endTime);

    @Query("""
            SELECT a
            FROM ActivitySession s
            JOIN s.animatorIds a
            WHERE s.id <> :sessionId
              AND s.sessionDate = :date
              AND s.startTime < :endTime
              AND s.endTime > :startTime
            """)
    Set<Long> findBusyAnimatorIdsForOtherSessions(
            @Param("sessionId") Long sessionId,
            @Param("date") LocalDate date,
            @Param("startTime") LocalTime startTime,
            @Param("endTime") LocalTime endTime);
}
