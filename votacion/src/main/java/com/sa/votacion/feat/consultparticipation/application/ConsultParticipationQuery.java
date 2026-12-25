package com.sa.votacion.feat.consultparticipation.application;

public record ConsultParticipationQuery(
    Long electionId,
    String departmentCode,
    String municipalityCode) {}
