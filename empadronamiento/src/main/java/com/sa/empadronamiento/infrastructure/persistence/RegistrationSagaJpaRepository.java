package com.sa.empadronamiento.infrastructure.persistence;

import com.sa.empadronamiento.domain.SagaState;
import jakarta.persistence.LockModeType;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RegistrationSagaJpaRepository
    extends JpaRepository<RegistrationSagaJpaEntity, UUID> {
  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select s from RegistrationSagaJpaEntity s where s.id = :id")
  Optional<RegistrationSagaJpaEntity> findByIdForUpdate(@Param("id") UUID id);

  @Query("select s.id from RegistrationSagaJpaEntity s "
      + "where s.state = :state and s.updatedAt < :updatedBefore order by s.updatedAt")
  List<UUID> findIds(@Param("state") SagaState state,
      @Param("updatedBefore") OffsetDateTime updatedBefore, Limit limit);

  List<RegistrationSagaJpaEntity> findByElectionIdAndUserIdOrderByCreatedAtDesc(
      Long electionId, Long userId);
}
