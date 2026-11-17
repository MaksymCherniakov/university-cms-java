package com.university_cms.repository;

import com.university_cms.dto.row.LessonGroupRow;
import com.university_cms.dto.row.LessonRow;
import com.university_cms.model.Lesson;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;

@Repository
public interface LessonRepository extends JpaRepository<Lesson, Long> {

    @Query("""
            SELECT lesson.id, lesson.date, timeSlot.pairNumber, timeSlot.startTime, timeSlot.endTime,
                   subject.name, lesson.type, user.firstName, user.lastName, room.building, room.name,
                   lesson.cancelled
            FROM Lesson lesson
                JOIN lesson.timeSlot timeSlot
                JOIN lesson.subject subject
                JOIN lesson.teacher teacher
                JOIN teacher.user user
                JOIN lesson.room room
            ORDER BY lesson.date, timeSlot.pairNumber
            """)
    List<LessonRow> findAllRows();

    @Query("""
            SELECT lesson.id, faculty.shortName, studentGroup.name
            FROM Lesson lesson
                JOIN lesson.groups studentGroup
                JOIN studentGroup.faculty faculty
            WHERE lesson.id IN :lessonIds
            ORDER BY faculty.shortName, studentGroup.name
            """)
    List<LessonGroupRow> findGroupRowsByLessonIds(@Param("lessonIds") Collection<Long> lessonIds);

}
