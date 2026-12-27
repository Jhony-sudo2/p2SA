package com.sa.empadronamiento.feat.registerelectoral.application.error;

public class UserNotFoundForRegistrationException extends RegistrationRejectedException {
    public UserNotFoundForRegistrationException(Long userId) {
        super("No se encontró un usuario con el ID: " + userId + " para el registro electoral.");
    }
    
}
