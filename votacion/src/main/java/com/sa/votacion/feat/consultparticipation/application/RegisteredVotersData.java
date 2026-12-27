package com.sa.votacion.feat.consultparticipation.application;

public record RegisteredVotersData(
    String departmentCode, String municipalityCode, long registeredVoters) {}
