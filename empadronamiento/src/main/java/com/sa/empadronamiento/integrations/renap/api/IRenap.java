package com.sa.empadronamiento.integrations.renap.api;

import java.util.Optional;

public interface IRenap {
    Optional<Citizen> findCitizenByCui(String cui);
}
