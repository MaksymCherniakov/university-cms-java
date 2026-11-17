package com.university_cms.dto.row;

import com.university_cms.model.enums.LessonType;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/**
 * One row of the lesson table.
 * The repository fills all fields except groupNames (a lesson can have several groups, they are read by a second
 * query); the service then adds them with {@link #withGroupNames(List)}.
 */
public record LessonRow(Long id, LocalDate date, Integer pairNumber, LocalTime startTime, LocalTime endTime,
                        String subjectName, LessonType type, String teacherFirstName, String teacherLastName,
                        String building, String roomName, Boolean cancelled, List<String> groupNames) {

    public LessonRow(Long id, LocalDate date, Integer pairNumber, LocalTime startTime, LocalTime endTime,
                     String subjectName, LessonType type, String teacherFirstName, String teacherLastName,
                     String building, String roomName, Boolean cancelled) {
        this(id, date, pairNumber, startTime, endTime, subjectName, type, teacherFirstName, teacherLastName,
                building, roomName, cancelled, List.of());
    }

    public LessonRow withGroupNames(List<String> currentGroupNames) {
        return new LessonRow(id, date, pairNumber, startTime, endTime, subjectName, type, teacherFirstName,
                teacherLastName, building, roomName, cancelled, List.copyOf(currentGroupNames));
    }

}
