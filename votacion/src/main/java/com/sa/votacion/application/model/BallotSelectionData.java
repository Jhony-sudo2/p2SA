package com.sa.votacion.application.model;

import com.sa.votacion.domain.PublicOffice;

public record BallotSelectionData(
    PublicOffice publicOffice,
    Long candidacyId,
    boolean blank) {}
