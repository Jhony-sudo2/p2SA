package com.sa.votacion.feat.consultparticipation.application;

import java.math.BigDecimal;

public record ParticipationMetricData(
    String scope,
    String scopeCode,
    long registeredVoters,
    long participants,
    BigDecimal participationPercentage,
    BigDecimal abstentionPercentage) {}
