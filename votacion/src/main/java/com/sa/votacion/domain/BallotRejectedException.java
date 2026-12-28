package com.sa.votacion.domain;

/** La papeleta incluye una candidatura por la que ese votante no puede votar. */
public class BallotRejectedException extends RuntimeException {
  public BallotRejectedException(String message) {
    super(message);
  }
}
