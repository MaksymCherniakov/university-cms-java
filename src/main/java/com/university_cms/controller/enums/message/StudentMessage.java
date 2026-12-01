package com.university_cms.controller.enums.message;

/**
 * The messages that the student list page shows after a redirect. The key is the key of messages.properties.
 */
public enum StudentMessage {

    CREATED("students.created"),
    UPDATED("students.updated"),
    DELETED("students.deleted"),
    HAS_OTHER_ROLES("students.delete.hasOtherRoles"),
    GROUP_ASSIGNED("students.group.assigned"),
    GROUP_REMOVED("students.group.removed"),
    GROUP_NOT_CHOSEN("students.group.notChosen"),
    INACTIVE("students.group.inactive");

    private final String key;

    StudentMessage(String key) {
        this.key = key;
    }

    public String getKey() {
        return key;
    }

}
