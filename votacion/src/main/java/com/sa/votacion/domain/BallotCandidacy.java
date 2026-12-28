package com.sa.votacion.domain;

/** Candidatura aprobada por la que se puede votar. La de presidencia no tiene municipio. */
public record BallotCandidacy(Long id, PublicOffice publicOffice, String municipalityCode) {}
