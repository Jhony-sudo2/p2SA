package com.sa.votacion.feat.castvote.application;

public record VoteSelectionCommand(String publicOffice, Long candidacyId, Boolean blank) {}
