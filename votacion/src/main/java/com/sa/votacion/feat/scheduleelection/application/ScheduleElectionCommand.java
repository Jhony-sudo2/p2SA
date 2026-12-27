package com.sa.votacion.feat.scheduleelection.application;

import com.sa.votacion.application.model.CandidacyData;
import com.sa.votacion.application.model.ElectionData;
import java.util.List;
import java.util.UUID;

public record ScheduleElectionCommand(
    UUID eventId, ElectionData election, List<CandidacyData> candidacies) {}
