package com.sa.votacion.feat.castvote.web;

import java.time.OffsetDateTime;

public record CastVoteResponse(Long electionId, OffsetDateTime acceptedAt, boolean accepted) {}
