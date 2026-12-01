package com.university_cms.exception.schedule;

import java.time.LocalDate;

public class LessonDateInPastException extends RuntimeException {

    public LessonDateInPastException(LocalDate date) {
        super("The date %s is in the past".formatted(date));
    }

}
