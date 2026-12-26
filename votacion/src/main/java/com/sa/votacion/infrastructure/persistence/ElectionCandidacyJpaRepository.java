package com.sa.votacion.infrastructure.persistence;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ElectionCandidacyJpaRepository
    extends JpaRepository<ElectionCandidacyJpaEntity, Long> {
  List<ElectionCandidacyJpaEntity> findByElectionIdOrderById(Long electionId);
}
