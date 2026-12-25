package com.sa.votacion.feat.registerelectoral.application;

import java.time.LocalDate;

public record RegisterElectoralCommand(
    Long electionId,
    Long userId,
    LocalDate registrationDate
) {
    
}
