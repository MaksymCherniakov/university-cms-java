package com.university_cms.exception.university;

public class GroupHasStudentsException extends RuntimeException {

    public GroupHasStudentsException(Long groupId) {
        super("Group %d has students".formatted(groupId));
    }

}
