package com.university_cms.dto.view.schedule;

import com.university_cms.dto.row.schedule.LessonRow;

public record LessonConflict(LessonConflictKind kind, String busyName, LessonRow busyLesson) {
}
