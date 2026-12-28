package com.sa.elecciones.elections.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class CuiTest {
  @Test
  void twoCuisWithTheSameDigitsAreEqual() {
    assertEquals(new Cui("1234567890101"), new Cui("1234567890101"));
  }

  @Test
  void anInvalidCuiCannotBeCreated() {
    assertThrows(IllegalArgumentException.class, () -> new Cui(null));
    assertThrows(IllegalArgumentException.class, () -> new Cui("123456789010"));
    assertThrows(IllegalArgumentException.class, () -> new Cui("12345678901012"));
    assertThrows(IllegalArgumentException.class, () -> new Cui("12345678901O1"));
    assertThrows(IllegalArgumentException.class, () -> new Cui(" 1234567890101"));
  }
}
