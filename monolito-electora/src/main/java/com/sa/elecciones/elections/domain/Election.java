package com.sa.elecciones.elections.domain;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.Period;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class Election {
  private static final int MINIMUM_CANDIDATE_AGE = 18;

  private final Long id;
  private final String code;
  private final String name;
  private OffsetDateTime partyRegistrationDeadline;
  private OffsetDateTime candidacyRegistrationDeadline;
  private OffsetDateTime voterRegistrationDeadline;
  private OffsetDateTime startDate;
  private OffsetDateTime endDate;
  private final OffsetDateTime createdAt;
  private OffsetDateTime updatedAt;
  private ElectionState state;

  public static Election create(String code, String name,
      OffsetDateTime partyDeadline, OffsetDateTime candidacyDeadline, OffsetDateTime voterDeadline,
      OffsetDateTime startDate, OffsetDateTime endDate, OffsetDateTime evaluationDate) {
    validateCalendar(evaluationDate, partyDeadline, candidacyDeadline, voterDeadline, startDate, endDate);
    if (code == null || code.isBlank() || name == null || name.isBlank()) {
      throw new IllegalArgumentException("Election code and name are required");
    }
    return new Election(null, code.trim(), name.trim(), partyDeadline, candidacyDeadline,
        voterDeadline, startDate, endDate, evaluationDate, null, ElectionState.CONFIGURACION);
  }

  public void changeCalendar(
      OffsetDateTime partyDeadline, OffsetDateTime candidacyDeadline, OffsetDateTime voterDeadline,
      OffsetDateTime startDate, OffsetDateTime endDate, OffsetDateTime evaluationDate) {
    require(state == ElectionState.CONFIGURACION, "Calendar can only change during CONFIGURACION");
    validateCalendar(evaluationDate, partyDeadline, candidacyDeadline, voterDeadline, startDate, endDate);
    this.partyRegistrationDeadline = partyDeadline;
    this.candidacyRegistrationDeadline = candidacyDeadline;
    this.voterRegistrationDeadline = voterDeadline;
    this.startDate = startDate;
    this.endDate = endDate;
    this.updatedAt = evaluationDate;
  }

  /** CONFIGURACION -> PROGRAMADA */
  public void schedule(SchedulingRequirements requirements, OffsetDateTime evaluationDate) {
    require(state == ElectionState.CONFIGURACION, "Only an election in CONFIGURACION can be scheduled");
    require(!evaluationDate.isBefore(candidacyRegistrationDeadline),
        "Candidacy registration deadline has not passed");
    require(requirements.hasApprovedPresidency(),
        "At least one approved presidential candidacy is required");
    require(requirements.hasPollingStation(), "At least one polling station is required");
    require(requirements.everyStationHasTable(),
        "Every polling station must have at least one electoral table");
    require(requirements.municipalitiesWithoutMayor().isEmpty(),
        "An approved mayoral candidacy is required for municipality "
            + String.join(", ", requirements.municipalitiesWithoutMayor()));
    changeState(ElectionState.PROGRAMADA, evaluationDate);
  }

  /** PROGRAMADA -> ABIERTA */
  public void open(OffsetDateTime evaluationDate) {
    require(state == ElectionState.PROGRAMADA, "Only a scheduled election can be opened");
    require(!evaluationDate.isBefore(startDate), "Election start time has not arrived");
    require(evaluationDate.isBefore(endDate), "Election end time has already passed");
    changeState(ElectionState.ABIERTA, evaluationDate);
  }

  /** ABIERTA -> CERRADA */
  public void close(OffsetDateTime evaluationDate) {
    require(state == ElectionState.ABIERTA, "Only an open election can be closed");
    require(!evaluationDate.isBefore(endDate), "Election end time has not arrived");
    changeState(ElectionState.CERRADA, evaluationDate);
  }

  /** CERRADA -> PUBLICADA */
  public void publish(OffsetDateTime publicationDate) {
    require(state == ElectionState.CERRADA, "Only a closed election can become PUBLICADA");
    changeState(ElectionState.PUBLICADA, publicationDate);
  }

  /** Vale para registrar un partido y para corregirlo. */
  public void requirePartyRegistrationOpen(OffsetDateTime evaluationDate) {
    requireRegistrationOpen(evaluationDate, partyRegistrationDeadline);
  }

  /** Vale para registrar una candidatura y para corregirla. */
  public void requireCandidacyRegistrationOpen(OffsetDateTime evaluationDate) {
    requireRegistrationOpen(evaluationDate, candidacyRegistrationDeadline);
  }

  /** La edad se cuenta al día en que empieza la elección. */
  public void requireCandidateOfLegalAge(LocalDate birthDate) {
    int age = Period.between(birthDate, startDate.toLocalDate()).getYears();
    require(age >= MINIMUM_CANDIDATE_AGE, "Candidate must be at least 18 on election day");
  }

  private void requireRegistrationOpen(OffsetDateTime evaluationDate, OffsetDateTime deadline) {
    if (evaluationDate == null) {
      throw new IllegalArgumentException("Evaluation date is required");
    }
    require(state == ElectionState.CONFIGURACION && evaluationDate.isBefore(deadline),
        "Registration is closed for this election");
  }

  private void changeState(ElectionState newState, OffsetDateTime changedAt) {
    state = newState;
    updatedAt = changedAt;
  }

  private static void validateCalendar(OffsetDateTime evaluationDate, OffsetDateTime partyDeadline,
      OffsetDateTime candidacyDeadline, OffsetDateTime voterDeadline,
      OffsetDateTime startDate, OffsetDateTime endDate) {
    if (evaluationDate == null || partyDeadline == null || candidacyDeadline == null || voterDeadline == null
        || startDate == null || endDate == null) {
      throw new IllegalArgumentException("Evaluation date and all election dates are required");
    }
    if (!evaluationDate.isBefore(partyDeadline)
        || !partyDeadline.isBefore(candidacyDeadline)
        || !candidacyDeadline.isBefore(voterDeadline)
        || voterDeadline.isAfter(startDate)
        || !startDate.isBefore(endDate)) {
      throw new IllegalArgumentException("Election dates are not in a valid order");
    }
  }

  private static void require(boolean condition, String message) {
    if (!condition) {
      throw new ElectionRuleException(message);
    }
  }
}
