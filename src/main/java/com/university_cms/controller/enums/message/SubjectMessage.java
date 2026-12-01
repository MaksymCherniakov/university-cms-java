package com.university_cms.controller.enums.message;

/**
 * The messages that the subject list page shows after a redirect. The key is the key of messages.properties; an enum
 * constant instead of a string in the controller rules out a typo in the key.
 */
public enum SubjectMessage {

    CREATED("subjects.created"),
    UPDATED("subjects.updated"),
    DELETED("subjects.deleted"),
    IN_USE("subjects.delete.inUse");

    private final String key;

    SubjectMessage(String key) {
        this.key = key;
    }

    public String getKey() {
        return key;
    }

}
