package com.university_cms.controller.enums.message;

public enum LessonMessage {

    CREATED("lessons.created"),
    UPDATED("lessons.updated"),
    CANCELLED("lessons.cancelled"),
    IS_PAST("lessons.error.past"),
    IS_CANCELLED("lessons.error.cancelled");

    private final String key;

    LessonMessage(String key) {
        this.key = key;
    }

    public String getKey() {
        return key;
    }

}
