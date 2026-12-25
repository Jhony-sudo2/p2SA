package com.sa.votacion.application.model;

import com.sa.elecciones.elections.domain.PublicOffice;

public record BallotSelectionCountData(
    String municipalityCode,
    PublicOffice publicOffice,
    Long candidacyId,
    boolean blank,
    long votes) {}
