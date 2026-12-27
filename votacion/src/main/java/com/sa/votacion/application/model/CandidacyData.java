package com.sa.votacion.application.model;

import com.sa.votacion.domain.PublicOffice;

/** Candidatura aprobada de la papeleta congelada al programar la elección. */
public record CandidacyData(
    Long id,
    Long electionId,
    String partyCode,
    String candidateCui,
    PublicOffice publicOffice,
    String municipalityCode,
    String departmentCode,
    String photoFileId) {}
