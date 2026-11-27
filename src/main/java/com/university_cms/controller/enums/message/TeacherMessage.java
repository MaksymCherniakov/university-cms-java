package com.university_cms.controller.enums.message;

public enum TeacherMessage {

    CREATED("teachers.created"),
    UPDATED("teachers.updated");

    private final String key;

    TeacherMessage(String key) {
        this.key = key;
    }

    public String getKey() {
        return key;
    }

}
