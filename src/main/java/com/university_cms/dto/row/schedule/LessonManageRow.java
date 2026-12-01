package com.university_cms.dto.row.schedule;

import java.util.List;

public record LessonManageRow(LessonRow lesson, Boolean canChange, Long subjectId, Long teacherId, Long roomId,
                              Long timeSlotId, List<Long> groupIds) {
}
