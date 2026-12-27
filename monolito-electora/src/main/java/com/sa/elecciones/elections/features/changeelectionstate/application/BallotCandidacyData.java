package com.sa.elecciones.elections.features.changeelectionstate.application;

import com.sa.elecciones.elections.domain.PublicOffice;

/** Candidatura de la papeleta congelada. El municipio y su departamento solo existen en alcaldía. */
public record BallotCandidacyData(
    Long id,
    String partyCode,
    String candidateCui,
    PublicOffice publicOffice,
    String municipalityCode,
    String departmentCode,
    String photoFileId) {}
