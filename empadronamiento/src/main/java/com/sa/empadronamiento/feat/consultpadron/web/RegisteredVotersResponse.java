package com.sa.empadronamiento.feat.consultpadron.web;

public record RegisteredVotersResponse(
    String departmentCode, String municipalityCode, long registeredVoters) {}
