package com.university_cms.exception.university;

public class GroupHasLessonsException extends RuntimeException {

    public GroupHasLessonsException(Long groupId) {
        super("Group %d has lessons".formatted(groupId));
    }

}
