package com.sa.votacion.infrastructure.persistence;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ElectionJpaRepository extends JpaRepository<ElectionJpaEntity, Long> {
  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select election from ElectionJpaEntity election where election.id = :id")
  Optional<ElectionJpaEntity> findByIdForUpdate(@Param("id") Long id);
}
