package com.sa.empadronamiento.feat.registerelectoral.application.error;

public class UserInvalidException extends RegistrationRejectedException {
    public UserInvalidException(Long userId) {
        super("User with ID " + userId + " is invalid for registration.");
    }
    
}
