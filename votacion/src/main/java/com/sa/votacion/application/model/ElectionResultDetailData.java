package com.sa.votacion.application.model;

import java.math.BigDecimal;

public record ElectionResultDetailData(
    Long candidacyId,
    long votes,
    BigDecimal percentage) {}
