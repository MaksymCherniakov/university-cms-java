package com.university_cms.exception.schedule;

public class LessonNotOwnedException extends RuntimeException {

    public LessonNotOwnedException(Long lessonId) {
        super("Lesson %d belongs to another teacher".formatted(lessonId));
    }

}
