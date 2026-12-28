package com.sa.elecciones.elections.features.correctcandidacy.application;

import com.sa.elecciones.elections.application.ElectionFileRules;
import com.sa.elecciones.elections.application.exception.ElectionConflictException;
import com.sa.elecciones.elections.application.exception.ElectionForbiddenException;
import com.sa.elecciones.elections.application.exception.ElectionNotFoundException;
import com.sa.elecciones.elections.application.model.CandidacyData;
import com.sa.elecciones.elections.application.model.ElectionData;
import com.sa.elecciones.elections.application.model.ReviewHistoryData;
import com.sa.elecciones.elections.application.port.out.ICandidacyRepository;
import com.sa.elecciones.elections.application.port.out.IElectionRepository;
import com.sa.elecciones.elections.application.port.out.IFileStorage;
import com.sa.elecciones.elections.application.port.out.IPollingStationRepository;
import com.sa.elecciones.elections.application.port.out.IReviewHistoryRepository;
import com.sa.elecciones.elections.domain.Cui;
import com.sa.elecciones.elections.domain.PublicOffice;
import com.sa.elecciones.elections.domain.ReviewRequest;
import com.sa.elecciones.integrations.renap.api.Citizen;
import com.sa.elecciones.integrations.renap.api.IRenap;
import com.sa.elecciones.territories.application.api.ITerritoryService;
import com.sa.elecciones.users.application.api.IUserLookUp;
import com.sa.elecciones.users.application.model.UserModel;
import java.time.OffsetDateTime;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CorrectCandidacyUseCase {
  private final ICandidacyRepository candidacyRepository;
  private final IElectionRepository electionRepository;
  private final IReviewHistoryRepository historyRepository;
  private final IFileStorage fileStorage;
  private final IRenap renap;
  private final ITerritoryService territoryService;
  private final IPollingStationRepository stationRepository;
  private final IUserLookUp userLookUp;

  public CorrectCandidacyUseCase(ICandidacyRepository candidacyRepository,
      IElectionRepository electionRepository, IReviewHistoryRepository historyRepository,
      IFileStorage fileStorage, IRenap renap, ITerritoryService territoryService,
      IPollingStationRepository stationRepository, IUserLookUp userLookUp) {
    this.candidacyRepository = candidacyRepository;
    this.electionRepository = electionRepository;
    this.historyRepository = historyRepository;
    this.fileStorage = fileStorage;
    this.renap = renap;
    this.territoryService = territoryService;
    this.stationRepository = stationRepository;
    this.userLookUp = userLookUp;
  }

  @Transactional
  public CorrectCandidacyResult execute(CorrectCandidacyCommand command) {
    if (command.evaluationDate() == null) {
      throw new IllegalArgumentException("Evaluation date is required");
    }
    CandidacyData current = candidacyRepository.findCandidacyById(command.candidacyId())
        .orElseThrow(() -> new ElectionNotFoundException("Candidacy not found"));
    if (!current.createdByUserId().equals(command.representativeId())) {
      throw new ElectionForbiddenException("Only the party representative can correct this candidacy");
    }
    ElectionData election = electionRepository.findElectionByIdForUpdate(current.electionId())
        .orElseThrow(() -> new ElectionNotFoundException("Election not found"));
    ReviewRequest request = new ReviewRequest(current.state());
    request.correct();
    election.toDomain().requireCandidacyRegistrationOpen(command.evaluationDate());

    Cui candidateCui = new Cui(command.candidateCui());
    validateCandidate(command.representativeId(), candidateCui, election);
    if (command.publicOffice() == null) {
      throw new IllegalArgumentException("Public office is required");
    }
    String municipality = command.municipalityCode();
    if (command.publicOffice() == PublicOffice.PRESIDENCIA) {
      if (municipality != null && !municipality.isBlank()) {
        throw new IllegalArgumentException("Presidential candidacies cannot have a municipality");
      }
      municipality = null;
    } else {
      if (municipality == null || municipality.isBlank()) {
        throw new IllegalArgumentException("Municipality is required for mayoral candidacies");
      }
      territoryService.getMunicipalityById(municipality);
      if (!stationRepository.hasStationForMunicipality(election.id(), municipality)) {
        throw new ElectionConflictException("Municipality has no polling station for this election");
      }
    }
    if (candidacyRepository.existsActiveCandidate(election.id(), candidateCui.value(), current.id())) {
      throw new ElectionConflictException("Candidate already has an active candidacy in this election");
    }
    if (candidacyRepository.existsActiveOffice(election.id(), current.politicalPartyId(),
        command.publicOffice(), municipality, current.id())) {
      throw new ElectionConflictException("Party already has an active candidacy for this office");
    }
    ElectionFileRules.validateImage(command.photo(), "Candidate photo");
    ElectionFileRules.validatePdf(command.legalDocument(), "Legal document");
    String photoId = null;
    String documentId = null;
    try {
      photoId = fileStorage.store("candidacies/photos", command.photo(), false);
      documentId = fileStorage.store("candidacies/documents", command.legalDocument(), false);
      OffsetDateTime evaluationDate = command.evaluationDate();
      CandidacyData updated = new CandidacyData(current.id(), current.electionId(), current.electionCode(),
          current.politicalPartyId(), current.partyCode(), current.createdByUserId(),
          candidateCui.value(), command.publicOffice(), municipality, photoId, documentId,
          request.getState(), current.createdAt(), evaluationDate);
      CandidacyData saved = candidacyRepository.saveCandidacy(updated);
      historyRepository.saveReviewHistory(new ReviewHistoryData(null, null, current.id(), current.state(),
          request.getState(), "Candidatura corregida por el representante",
          command.representativeId(), evaluationDate));
      deleteQuietly(current.photoFileId());
      deleteQuietly(current.legalDocumentFileId());
      return new CorrectCandidacyResult(saved);
    } catch (RuntimeException exception) {
      deleteQuietly(photoId);
      deleteQuietly(documentId);
      throw exception;
    }
  }

  private void validateCandidate(Long representativeId, Cui candidateCui, ElectionData election) {
    ensureCandidateIsNotRepresentative(representativeId, candidateCui);
    Citizen citizen = renap.findCitizenByCui(candidateCui.value())
        .orElseThrow(() -> new ElectionConflictException("Candidate was not found in RENAP"));
    if (!citizen.enabled() || citizen.birthDate() == null) {
      throw new ElectionConflictException("Candidate is not enabled in RENAP");
    }
    election.toDomain().requireCandidateOfLegalAge(citizen.birthDate());
  }

  private void ensureCandidateIsNotRepresentative(Long representativeId, Cui candidateCui) {
    String representativeCui = userLookUp.findById(representativeId)
        .map(UserModel::cui)
        .orElseThrow(() -> new ElectionNotFoundException("Representative account not found"));
    if (representativeCui != null && representativeCui.trim().equals(candidateCui.value())) {
      throw new ElectionConflictException("The party representative cannot be its own candidate");
    }
  }

  private void deleteQuietly(String fileId) {
    if (fileId != null) {
      try {
        fileStorage.delete(fileId);
      } catch (RuntimeException ignored) {
        // A failed compensating delete is handled by storage lifecycle cleanup.
      }
    }
  }
}
