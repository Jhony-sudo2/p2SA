package com.sa.votacion.feat.castvote.application;

import java.time.OffsetDateTime;

public record CastVoteResult(Long electionId, OffsetDateTime acceptedAt, boolean accepted) {}
