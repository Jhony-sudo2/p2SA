package com.sa.empadronamiento.integrations.renap.infrastructure;

import org.springframework.stereotype.Component;

import com.sa.empadronamiento.integrations.renap.api.Citizen;
import com.sa.empadronamiento.integrations.renap.infrastructure.client.dto.CitizenResponse;

@Component
public class RenapMapper {

    public Citizen toCitizen(
            CitizenResponse response
    ) {

        return new Citizen(
                response.cui(),
                response.firstNames(),
                response.lastNames(),
                response.birthDate(),
                response.departmentCode(),
                response.municipalityCode(),
                Boolean.TRUE.equals(response.enabled()),
                response.updatedAt()
        );
    }

}
