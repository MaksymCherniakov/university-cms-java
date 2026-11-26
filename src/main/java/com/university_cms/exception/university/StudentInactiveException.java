package com.university_cms.exception.university;

/**
 * A deactivated student cannot be put into a group. The controller shows the error near the field of the student.
 */
public class StudentInactiveException extends RuntimeException {

    public StudentInactiveException(Long studentId) {
        super("Student %d is deactivated".formatted(studentId));
    }

}
