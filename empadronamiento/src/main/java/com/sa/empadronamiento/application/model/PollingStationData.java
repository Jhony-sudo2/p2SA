package com.sa.empadronamiento.application.model;

public record PollingStationData(
    Long id,
    String code,
    String name,
    String address,
    String departmentCode,
    String municipalityCode) {}
