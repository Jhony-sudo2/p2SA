package com.sa.elecciones.elections.application.port.out;

import com.sa.elecciones.elections.application.model.ElectionData;
import java.util.Optional;

public interface IElectionRepository {
  Optional<ElectionData> findElectionByCode(String code);
  Optional<ElectionData> findElectionById(Long id);

  /** Bloquea la elección hasta que termine la transacción: su estado no puede cambiar mientras tanto. */
  Optional<ElectionData> findElectionByCodeForUpdate(String code);

  /** Igual que {@link #findElectionByCodeForUpdate}, pero por id. */
  Optional<ElectionData> findElectionByIdForUpdate(Long id);

  ElectionData saveElection(ElectionData election);
}
