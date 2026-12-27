package com.sa.empadronamiento.domain;

public enum SagaState {
  INICIADA,
  COMPLETADA,
  /** Falló y todavía falta liberar el lugar. */
  COMPENSANDO,
  COMPENSADA,
  /** Falló sin haber apartado ningún lugar: no hay nada que deshacer. */
  FALLIDA
}
