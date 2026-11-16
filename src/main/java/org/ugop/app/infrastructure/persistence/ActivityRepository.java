package org.ugop.app.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

public interface ActivityRepository extends JpaRepository<Activity, Long> {

    List<Activity> findByStatus(ActivityStatus status);

    List<Activity> findByTypeAndStatus(ActivityType type, ActivityStatus status);

    List<Activity> findByStartDateBetween(LocalDate start, LocalDate end);

    @Query("""
            SELECT a FROM Activity a
            WHERE (:onlyPublished = false OR a.status = 'PUBLISHED')
              AND (:type IS NULL OR a.type = :type)
              AND (:vacationPeriod IS NULL OR a.vacationPeriod = :vacationPeriod)
              AND (:fromDate IS NULL OR a.endDate >= :fromDate)
              AND (:toDate IS NULL OR a.startDate <= :toDate)
            ORDER BY a.startDate ASC
            """)
    List<Activity> searchActivities(
            @Param("onlyPublished") boolean onlyPublished,
            @Param("type") ActivityType type,
            @Param("vacationPeriod") VacationPeriod vacationPeriod,
            @Param("fromDate") LocalDate fromDate,
            @Param("toDate") LocalDate toDate);

    @Query("""
            SELECT a
            FROM Activity act
            JOIN act.animatorIds a
            WHERE act.id <> :activityId
              AND act.status <> 'CANCELLED'
              AND act.startDate <= :endDate
              AND act.endDate >= :startDate
            """)
    Set<Long> findBusyAnimatorIdsOnPeriod(
            @Param("activityId") Long activityId,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate);
}