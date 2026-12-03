package com.university_cms.controller.enums.message;

public enum UserMessage {

    CREATED("admin.users.created"),
    UPDATED("admin.users.updated"),
    DEACTIVATED("admin.users.deactivated"),
    ACTIVATED("admin.users.activated"),
    PASSWORD_RESET("admin.users.passwordReset"),
    ROLE_NOT_ASSIGNABLE("admin.users.error.roleNotAssignable"),
    OWNER_ROLES("admin.users.error.ownerRoles"),
    OWNER_LOCKED("admin.users.error.ownerLocked"),
    SELF_DEACTIVATION("admin.users.error.selfDeactivation"),
    TEACHER_HAS_LESSONS("admin.users.error.teacherHasLessons"),
    SELF_PASSWORD_RESET("admin.users.error.selfPasswordReset");

    private final String key;

    UserMessage(String key) {
        this.key = key;
    }

    public String getKey() {
        return key;
    }

}
