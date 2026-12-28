package com.sa.empadronamiento.feat.scheduleelection.application;

import com.sa.empadronamiento.application.model.ElectionData;
import java.util.UUID;

public record ScheduleElectionCommand(UUID eventId, ElectionData election) {}
