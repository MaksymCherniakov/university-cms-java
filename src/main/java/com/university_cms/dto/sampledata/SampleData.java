package com.university_cms.dto.sampledata;

import com.university_cms.model.enums.LessonType;

import java.time.DayOfWeek;
import java.util.List;

/**
 * The content of src/main/resources/sample-data.json: the sample data for the "create-sample-data" profile.
 * Records refer to each other by name: a department to its faculty by the faculty short name ("FIT"),
 * a student and a lesson to a group as "FIT-107", a lesson to its teacher by the teacher last name, and so on.
 */
public record SampleData(List<FacultyData> faculties, List<DepartmentData> departments, List<SubjectData> subjects,
                         List<RoomData> rooms, List<GroupData> groups, List<UserData> users,
                         List<TeacherData> teachers, List<StudentData> students, List<LessonData> lessons) {

    public record FacultyData(String name, String shortName) {
    }

    /** faculty - the short name of the faculty. */
    public record DepartmentData(String name, String faculty) {
    }

    /** department - the name of the department. */
    public record SubjectData(String code, String name, String department) {
    }

    public record RoomData(String building, String name, int capacity) {
    }

    /** name - three digits, the first one is the year of study (e.g. "107"); faculty - the faculty short name. */
    public record GroupData(String name, String faculty) {
    }

    /** A user without a teacher or student record. role - ADMIN or STAFF (OWNER is created only by a migration). */
    public record UserData(String firstName, String lastName, String role) {
    }

    /** department - the name of the department. */
    public record TeacherData(String firstName, String lastName, String department) {
    }

    /** group - the group as "FIT-107", or null when the student is not in a group yet. */
    public record StudentData(String firstName, String lastName, String group, boolean active) {
    }

    /**
     * A lesson of the current week. day - the day of the week; pair - the pair number; subject - the subject code;
     * teacher - the teacher last name; room - the room name; groups - the groups as "FIT-107".
     */
    public record LessonData(DayOfWeek day, int pair, String subject, String teacher, String room, LessonType type,
                             List<String> groups, boolean cancelled) {
    }

}
