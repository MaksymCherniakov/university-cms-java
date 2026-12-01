package com.university_cms.dto.view.schedule;

import com.university_cms.dto.row.schedule.LessonRow;

import java.time.LocalDate;
import java.util.List;

public record ScheduleDay(LocalDate date, List<LessonRow> lessons) {
}
