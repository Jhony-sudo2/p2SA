package com.sa.elecciones.elections.features.publishelection.application;

import java.time.OffsetDateTime;
import java.util.UUID;

public record PublishElectionCommand(
    UUID eventId, Long electionId, Long publishedByUserId, OffsetDateTime publicationDate) {}
