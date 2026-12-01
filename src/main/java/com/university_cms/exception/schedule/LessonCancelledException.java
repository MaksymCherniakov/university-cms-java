package com.university_cms.exception.schedule;

public class LessonCancelledException extends RuntimeException {

    public LessonCancelledException(Long lessonId) {
        super("Lesson %d is cancelled".formatted(lessonId));
    }

}
