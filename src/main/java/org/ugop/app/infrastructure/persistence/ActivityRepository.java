package org.ugop.app.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface ActivityRepository extends JpaRepository<Activity, Long> {

    List<Activity> findByStatus(ActivityStatus status);

    List<Activity> findByTypeAndStatus(ActivityType type, ActivityStatus status);

    List<Activity> findByStartDateBetween(LocalDate start, LocalDate end);
}