package com.sa.empadronamiento.infrastructure.persistence;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ElectoralRegistrationJpaRepository
    extends JpaRepository<ElectoralRegistrationJpaEntity, Long> {
  Optional<ElectoralRegistrationJpaEntity> findByElectionIdAndUserId(Long electionId, Long userId);

  List<ElectoralRegistrationJpaEntity> findByElectionId(Long electionId);

  List<ElectoralRegistrationJpaEntity> findByElectionIdAndElectoralTableId(
      Long electionId, Long electoralTableId);

  List<ElectoralRegistrationJpaEntity> findByElectionIdAndMunicipalityCode(
      Long electionId, String municipalityCode);

  boolean existsByElectionIdAndUserId(Long electionId, Long userId);

  long countByElectionId(Long electionId);

  @Query("select min(registration.departmentCode) as departmentCode, "
      + "registration.municipalityCode as municipalityCode, "
      + "count(registration.id) as registeredVoters "
      + "from ElectoralRegistrationJpaEntity registration "
      + "where registration.electionId = :electionId "
      + "group by registration.municipalityCode")
  List<RegisteredVotersProjection> countByMunicipality(@Param("electionId") Long electionId);

  long countByElectionIdAndElectoralTableId(Long electionId, Long electoralTableId);
}
