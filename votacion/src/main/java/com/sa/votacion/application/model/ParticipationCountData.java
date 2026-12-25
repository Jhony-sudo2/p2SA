package com.sa.votacion.application.model;

public record ParticipationCountData(
    String departmentCode,
    String municipalityCode,
    long registeredVoters,
    long participants) {}
