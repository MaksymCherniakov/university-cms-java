package com.university_cms.exception.schedule;

public class LessonInPastException extends RuntimeException {

    public LessonInPastException(Long lessonId) {
        super("Lesson %d is in the past".formatted(lessonId));
    }

}
