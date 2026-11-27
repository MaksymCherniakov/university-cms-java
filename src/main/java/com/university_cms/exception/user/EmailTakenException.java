package com.university_cms.exception.user;

/**
 * Another user already has this email (compared without case). The controller shows the error near the field.
 */
public class EmailTakenException extends RuntimeException {

    public EmailTakenException(String email, Throwable cause) {
        super("The email %s is already taken".formatted(email), cause);
    }

}
