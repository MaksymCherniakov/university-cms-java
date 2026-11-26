package com.university_cms.dto.view.university;

import com.university_cms.dto.row.university.GroupRow;
import com.university_cms.dto.row.university.StudentRow;
import com.university_cms.dto.row.university.SubjectRow;

import java.util.List;

/**
 * The page of one group: the group, its faculty, its students and its subjects (the different subjects of its
 * lessons).
 */
public record GroupDetails(Long id, String facultyShortName, String name, String facultyName,
                           List<StudentRow> students, List<SubjectRow> subjects) {

    /** The group as it is shown everywhere in the application, e.g. "FIT-107". */
    public String displayName() {
        return GroupRow.displayName(facultyShortName, name);
    }

    public int studentCount() {
        return students.size();
    }

}
