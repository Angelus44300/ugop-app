package org.ugop.app.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ActivitySessionRepository extends JpaRepository<ActivitySession, Long> {
}
