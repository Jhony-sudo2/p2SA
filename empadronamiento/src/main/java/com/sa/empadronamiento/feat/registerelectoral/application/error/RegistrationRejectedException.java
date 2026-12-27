package com.sa.empadronamiento.feat.registerelectoral.application.error;

/** Motivo por el que no procede un empadronamiento; su mensaje se puede mostrar al ciudadano. */
public abstract class RegistrationRejectedException extends RuntimeException {
  protected RegistrationRejectedException(String message) {
    super(message);
  }
}
