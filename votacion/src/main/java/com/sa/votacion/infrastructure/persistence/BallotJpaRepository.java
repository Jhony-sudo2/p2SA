package com.sa.votacion.infrastructure.persistence;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BallotJpaRepository extends JpaRepository<BallotJpaEntity, Long> {
  Optional<BallotJpaEntity> findByBallotToken(String ballotToken);

  List<BallotJpaEntity> findByElectionId(Long electionId);

  List<BallotJpaEntity> findByElectionIdAndMunicipalityCode(
      Long electionId, String municipalityCode);

  long countByElectionId(Long electionId);

  @Query("select ballot.municipalityCode as municipalityCode, count(ballot.id) as ballots "
      + "from BallotJpaEntity ballot where ballot.electionId = :electionId "
      + "group by ballot.municipalityCode")
  List<MunicipalityBallotsProjection> countByMunicipality(@Param("electionId") Long electionId);

  long countByElectionIdAndMunicipalityCode(Long electionId, String municipalityCode);
}
