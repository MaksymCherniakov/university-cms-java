package com.university_cms.dto.row.schedule;

import com.university_cms.model.enums.LessonType;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/**
 * One row of the lesson table. A lesson can be for several groups, so groupNames is a list ("FIT-107", "FIT-108").
 */
public record LessonRow(Long id, LocalDate date, Integer pairNumber, LocalTime startTime, LocalTime endTime,
                        String subjectName, LessonType type, String teacherFirstName, String teacherLastName,
                        String building, String roomName, Boolean cancelled, List<String> groupNames) {
}
