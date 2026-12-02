package com.university_cms.exception.user;

public class PasswordNotChangedException extends RuntimeException {

    public PasswordNotChangedException(Long userId) {
        super("The new password of the user %d is the same as the current one".formatted(userId));
    }

}
