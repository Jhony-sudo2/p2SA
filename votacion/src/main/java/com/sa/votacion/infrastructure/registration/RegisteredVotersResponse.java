package com.sa.votacion.infrastructure.registration;

public record RegisteredVotersResponse(
    String departmentCode, String municipalityCode, long registeredVoters) {}
