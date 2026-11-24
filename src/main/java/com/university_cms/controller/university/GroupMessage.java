package com.university_cms.controller.university;

/**
 * The messages that the group list page shows after a redirect. The key is the key of messages.properties; an enum
 * constant instead of a string in the controller rules out a typo in the key.
 */
public enum GroupMessage {

    CREATED("groups.created"),
    UPDATED("groups.updated");

    private final String key;

    GroupMessage(String key) {
        this.key = key;
    }

    public String getKey() {
        return key;
    }

}
