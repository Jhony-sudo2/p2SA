package com.sa.empadronamiento.feat.registerelectoral.web;

import com.sa.empadronamiento.feat.registerelectoral.application.RegisterElectoralCommand;
import com.sa.empadronamiento.feat.registerelectoral.application.RegisterElectoralResult;

public class Mapper {
    public static RegisterResponse toResponse(RegisterElectoralResult result) {
        return new RegisterResponse(
            result.id(),
            result.cui(),
            result.name(),
            result.lastName(),
            result.birthDate(),
            result.municipalityCode(),
            result.registeredAt(),
            result.electionId(),
            result.assignedTableId(),
            result.assignedPollingStationId()
        );
    }

    public static RegisterElectoralCommand toCommand(
        RegisterElectoralRequest request, Long electionId, Long userId) {
        return new RegisterElectoralCommand(
            electionId,
            userId,
            request.registrationDate()
        );
    }
}
