package com.university_cms.exception.schedule;

import com.university_cms.dto.view.schedule.LessonConflict;

import java.util.List;

public class LessonConflictException extends RuntimeException {

    private final transient List<LessonConflict> conflicts;

    public LessonConflictException(List<LessonConflict> conflicts) {
        super("The lesson conflicts with other lessons: %s".formatted(conflicts));
        this.conflicts = List.copyOf(conflicts);
    }

    public List<LessonConflict> getConflicts() {
        return conflicts;
    }

}
