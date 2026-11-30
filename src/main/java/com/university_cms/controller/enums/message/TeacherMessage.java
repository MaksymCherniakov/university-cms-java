package com.university_cms.controller.enums.message;

public enum TeacherMessage {

    CREATED("teachers.created"),
    UPDATED("teachers.updated"),
    DELETED("teachers.deleted"),
    HAS_LESSONS("teachers.delete.hasLessons"),
    HAS_OTHER_ROLES("teachers.delete.hasOtherRoles");

    private final String key;

    TeacherMessage(String key) {
        this.key = key;
    }

    public String getKey() {
        return key;
    }

}
