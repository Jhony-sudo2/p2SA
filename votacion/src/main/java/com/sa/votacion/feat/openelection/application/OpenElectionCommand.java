package com.sa.votacion.feat.openelection.application;

import java.util.UUID;

public record OpenElectionCommand(UUID eventId, Long electionId) {}
