package com.university_cms.controller.university;

public enum TeacherMessage {

    CREATED("teachers.created");

    private final String key;

    TeacherMessage(String key) {
        this.key = key;
    }

    public String getKey() {
        return key;
    }

}
