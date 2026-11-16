package org.ugop.app.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

public interface LegacyActivityRepository extends JpaRepository<ActivityEntity, Long> {
}
