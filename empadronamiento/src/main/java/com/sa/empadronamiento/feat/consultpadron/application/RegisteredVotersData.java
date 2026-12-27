package com.sa.empadronamiento.feat.consultpadron.application;

public record RegisteredVotersData(
    String departmentCode, String municipalityCode, long registeredVoters) {}
