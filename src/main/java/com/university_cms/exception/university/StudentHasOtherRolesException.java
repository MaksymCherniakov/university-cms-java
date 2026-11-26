package com.university_cms.exception.university;

/**
 * The account of the student has other roles too (for example, STAFF), so the student is not deleted: deleting the
 * student deletes the account, and the account is still needed for the other roles.
 */
public class StudentHasOtherRolesException extends RuntimeException {

    public StudentHasOtherRolesException(Long studentId) {
        super("The account of student %d has other roles".formatted(studentId));
    }

}
