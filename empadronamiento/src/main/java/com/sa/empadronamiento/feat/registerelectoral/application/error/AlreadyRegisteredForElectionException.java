package com.sa.empadronamiento.feat.registerelectoral.application.error;

public class AlreadyRegisteredForElectionException extends RuntimeException {
  public AlreadyRegisteredForElectionException(Long electionId, Long userId) {
    super("El usuario con ID " + userId + " ya está empadronado en la elección " + electionId + ".");
  }
}
