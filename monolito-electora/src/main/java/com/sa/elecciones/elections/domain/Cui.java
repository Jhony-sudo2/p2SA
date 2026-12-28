package com.sa.elecciones.elections.domain;

/** CUI de una persona. No se puede crear uno que no tenga 13 dígitos. */
public record Cui(String value) {
  public Cui {
    if (value == null || !value.matches("\\d{13}")) {
      throw new IllegalArgumentException("CUI must contain 13 digits");
    }
  }
}
