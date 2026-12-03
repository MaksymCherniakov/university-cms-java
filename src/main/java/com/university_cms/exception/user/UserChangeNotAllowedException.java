package com.university_cms.exception.user;

public class UserChangeNotAllowedException extends RuntimeException {

    public enum Reason {
        ROLE_NOT_ASSIGNABLE,
        OWNER_ROLES,
        OWNER_LOCKED,
        SELF_DEACTIVATION,
        TEACHER_HAS_LESSONS,
        SELF_PASSWORD_RESET
    }

    private final Reason reason;

    public UserChangeNotAllowedException(Reason reason) {
        super("The change of the user is not allowed: " + reason);
        this.reason = reason;
    }

    public Reason getReason() {
        return reason;
    }

}
