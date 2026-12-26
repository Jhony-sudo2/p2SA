package com.sa.empadronamiento.feat.consultelectoralroll.application;

import java.math.BigDecimal;

public record ElectoralTableOccupancyData(
    Long electoralTableId,
    Long pollingStationId,
    String pollingStationCode,
    String pollingStationName,
    String departmentCode,
    String municipalityCode,
    String electoralTableCode,
    long initialCapacity,
    long occupied,
    long available,
    BigDecimal occupancyPercentage) {}
