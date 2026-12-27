package com.sa.empadronamiento.application.port.out;

import java.util.UUID;

public interface ISeatReleasePort {
  /** Se puede repetir: el monolito devuelve el lugar una sola vez. */
  void release(UUID sagaId);
}
