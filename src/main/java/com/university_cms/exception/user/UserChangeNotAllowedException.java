package com.university_cms.exception.user;

public class UserChangeNotAllowedException extends RuntimeException {

    public UserChangeNotAllowedException(String message) {
        super(message);
    }

}
