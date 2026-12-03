package com.university_cms.exception.schedule;

public class TeacherInactiveException extends RuntimeException {

    public TeacherInactiveException(Long teacherId) {
        super("Teacher %d is not active".formatted(teacherId));
    }

}
