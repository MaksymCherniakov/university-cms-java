package com.university_cms.dto.row;

/**
 * One group of one lesson. A lesson can have several groups, so they are read by a separate query
 * and then added to the LessonRow of their lesson.
 */
public record LessonGroupRow(Long lessonId, String facultyShortName, String groupName) {

    public String groupDisplayName() {
        return GroupRow.displayName(facultyShortName, groupName);
    }

}
