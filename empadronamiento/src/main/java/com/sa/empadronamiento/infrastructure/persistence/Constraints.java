package com.sa.empadronamiento.infrastructure.persistence;

import org.springframework.dao.DataIntegrityViolationException;

final class Constraints {
  private Constraints() {}

  static boolean violated(DataIntegrityViolationException exception, String constraint) {
    String message = exception.getMostSpecificCause().getMessage();
    return message != null && message.contains(constraint);
  }
}
