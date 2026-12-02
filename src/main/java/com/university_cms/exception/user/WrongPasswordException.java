package com.university_cms.exception.user;

public class WrongPasswordException extends RuntimeException {

    public WrongPasswordException(Long userId) {
        super("The current password of the user %d is wrong".formatted(userId));
    }

}
