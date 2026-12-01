package com.university_cms.exception.university;

public class TeacherHasLessonsException extends RuntimeException {

    public TeacherHasLessonsException(Long teacherId) {
        super("Teacher %d has lessons".formatted(teacherId));
    }

}
