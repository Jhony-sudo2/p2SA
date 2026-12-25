package com.sa.votacion.feat.registerelectoral.application.error;

public class UserInvalidException extends RuntimeException {
    public UserInvalidException(Long userId) {
        super("User with ID " + userId + " is invalid for registration.");
    }
    
}
