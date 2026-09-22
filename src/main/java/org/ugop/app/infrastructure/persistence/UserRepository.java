package org.ugop.app.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface UserRepository extends JpaRepository<org.ugop.app.infrastructure.persistence.UserEntity, Long> {
    Optional<org.ugop.app.infrastructure.persistence.UserEntity> findByEmail(String email);
    boolean existsByEmail(String email);
}