package com.sa.votacion.infrastructure.persistence;

import com.sa.votacion.application.model.BallotSelectionCountData;
import com.sa.votacion.application.model.VoterParticipationData;
import com.sa.votacion.domain.Ballot;
import com.sa.votacion.domain.BallotSelection;
import com.sa.votacion.domain.PublicOffice;
import com.sa.votacion.feat.castvote.application.port.out.ICastVoteRepository;
import com.sa.votacion.feat.closetally.application.port.out.ICloseAndTallyRepository;
import com.sa.votacion.feat.consultparticipation.application.port.out.IConsultParticipationRepository;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class VotacionesPersistenceAdapter implements ICastVoteRepository,
    ICloseAndTallyRepository, IConsultParticipationRepository {
  private final VoterParticipationJpaRepository participation;
  private final BallotJpaRepository ballots;
  private final BallotSelectionJpaRepository selections;

  public VotacionesPersistenceAdapter(
      VoterParticipationJpaRepository participation,
      BallotJpaRepository ballots,
      BallotSelectionJpaRepository selections) {
    this.participation = participation;
    this.ballots = ballots;
    this.selections = selections;
  }

  @Override
  @Transactional(readOnly = true)
  public boolean hasVoterParticipated(Long electionId, Long userId) {
    return participation.existsByElectionIdAndUserId(electionId, userId);
  }

  @Override
  @Transactional
  public void saveParticipationAndAnonymousBallot(
      VoterParticipationData participationData, Ballot ballot) {
    VoterParticipationJpaEntity participationEntity = new VoterParticipationJpaEntity();
    participationEntity.setElectionId(participationData.electionId());
    participationEntity.setUserId(participationData.userId());
    participationEntity.setElectoralTableId(participationData.electoralTableId());
    participationEntity.setVotedAt(participationData.votedAt());
    participation.saveAndFlush(participationEntity);

    BallotJpaEntity ballotEntity = new BallotJpaEntity();
    ballotEntity.setElectionId(ballot.getElectionId());
    ballotEntity.setMunicipalityCode(ballot.getMunicipalityCode());
    for (BallotSelection selection : ballot.getSelections()) {
      BallotSelectionJpaEntity selectionEntity = new BallotSelectionJpaEntity();
      selectionEntity.setPublicOffice(selection.publicOffice().name());
      selectionEntity.setCandidacyId(selection.candidacyId());
      selectionEntity.setBlank(selection.blank());
      ballotEntity.addSelection(selectionEntity);
    }
    ballots.saveAndFlush(ballotEntity);
  }

  @Override
  @Transactional(readOnly = true)
  public List<BallotSelectionCountData> findSelectionCounts(Long electionId) {
    return selections.tallyByElectionId(electionId).stream()
        .map(row -> new BallotSelectionCountData(
            row.getMunicipalityCode(), PublicOffice.valueOf(row.getPublicOffice()),
            row.getCandidacyId(), Boolean.TRUE.equals(row.getBlank()), row.getVoteCount()))
        .toList();
  }

  @Override
  @Transactional(readOnly = true)
  public long countAcceptedBallots(Long electionId) {
    return ballots.countByElectionId(electionId);
  }

  @Override
  @Transactional(readOnly = true)
  public long countAcceptedBallotsByMunicipality(Long electionId, String municipalityCode) {
    return ballots.countByElectionIdAndMunicipalityCode(electionId, municipalityCode);
  }

  @Override
  @Transactional(readOnly = true)
  public Map<String, Long> countParticipantsByMunicipality(Long electionId) {
    return ballots.countByMunicipality(electionId).stream()
        .collect(Collectors.toMap(
            MunicipalityBallotsProjection::getMunicipalityCode,
            MunicipalityBallotsProjection::getBallots));
  }
}
