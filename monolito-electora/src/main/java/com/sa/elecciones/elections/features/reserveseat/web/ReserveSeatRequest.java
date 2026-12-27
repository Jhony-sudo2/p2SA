package com.sa.elecciones.elections.features.reserveseat.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record ReserveSeatRequest(
    @NotNull @Positive Long electionId,
    @NotBlank @Size(max = 10) String municipalityCode) {}
