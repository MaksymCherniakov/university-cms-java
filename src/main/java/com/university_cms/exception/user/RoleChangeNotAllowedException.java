package com.university_cms.exception.user;

/**
 * A role cannot be added to or removed from a user because of a rule of SPEC (section 2 and US-40..43).
 * The message is shown to the administrator.
 */
public class RoleChangeNotAllowedException extends RuntimeException {

    public RoleChangeNotAllowedException(String message) {
        super(message);
    }

}
