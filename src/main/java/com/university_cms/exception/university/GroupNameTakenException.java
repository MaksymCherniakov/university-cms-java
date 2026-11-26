package com.university_cms.exception.university;

/**
 * The faculty already has a group with this name. The controller shows the error near the field of the name.
 */
public class GroupNameTakenException extends RuntimeException {

    public GroupNameTakenException(Long facultyId, String name) {
        this(facultyId, name, null);
    }

    public GroupNameTakenException(Long facultyId, String name, Throwable cause) {
        super("Faculty %d already has the group %s".formatted(facultyId, name), cause);
    }

}
