package com.sa.empadronamiento.feat.registerelectoral.application;

import java.time.LocalDate;

public record RegisterElectoralCommand(
    Long electionId,
    Long userId,
    LocalDate registrationDate
) {
    
}
