package com.sa.empadronamiento.infrastructure.persistence;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RegistrationSagaStepJpaRepository
    extends JpaRepository<RegistrationSagaStepJpaEntity, Long> {
  List<RegistrationSagaStepJpaEntity> findBySagaIdOrderByIdAsc(UUID sagaId);
}
