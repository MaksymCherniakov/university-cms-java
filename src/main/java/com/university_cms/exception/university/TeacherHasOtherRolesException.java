package com.university_cms.exception.university;

public class TeacherHasOtherRolesException extends RuntimeException {

    public TeacherHasOtherRolesException(Long teacherId) {
        super("The account of teacher %d has other roles".formatted(teacherId));
    }

}
