package com.university_cms.controller.enums.message;

/**
 * The messages that the group list page shows after a redirect. The key is the key of messages.properties; an enum
 * constant instead of a string in the controller rules out a typo in the key.
 */
public enum GroupMessage {

    CREATED("groups.created"),
    UPDATED("groups.updated"),
    DELETED("groups.deleted"),
    HAS_STUDENTS("groups.delete.hasStudents"),
    HAS_LESSONS("groups.delete.hasLessons"),
    STUDENT_ADDED("groups.students.added"),
    STUDENT_REMOVED("groups.students.removed");

    private final String key;

    GroupMessage(String key) {
        this.key = key;
    }

    public String getKey() {
        return key;
    }

}
