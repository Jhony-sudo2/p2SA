package com.sa.votacion.feat.consultparticipation.web;

public record ConsultParticipationRequest(
    Long electionId, String departmentCode, String municipalityCode) {}
