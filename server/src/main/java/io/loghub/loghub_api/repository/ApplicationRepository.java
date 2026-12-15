package io.loghub.loghub_api.repository;

import io.loghub.loghub_api.entity.ApplicationEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ApplicationRepository extends JpaRepository<ApplicationEntity, Long> {
    Optional<ApplicationEntity> findByKeyHashAndRevokedAtIsNull(String keyHash);

    boolean existsByName(String name);
}
