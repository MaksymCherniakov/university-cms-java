package com.university_cms.repository.schedule;

import com.university_cms.model.schedule.Lesson;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

@Repository
public interface LessonRepository extends JpaRepository<Lesson, Long> {

    @Query("""
            SELECT lesson
            FROM Lesson lesson
                JOIN FETCH lesson.subject subject
                JOIN FETCH lesson.teacher teacher
                JOIN FETCH teacher.user teacherUser
                JOIN FETCH lesson.room room
                JOIN FETCH lesson.timeSlot timeSlot
                JOIN FETCH lesson.groups lessonGroup
                JOIN FETCH lessonGroup.faculty faculty
            WHERE lesson.date BETWEEN :firstDay AND :lastDay
            ORDER BY lesson.date, timeSlot.pairNumber
            """)
    List<Lesson> findAllInPeriod(LocalDate firstDay, LocalDate lastDay);

    @Query("""
            SELECT lesson
            FROM Lesson lesson
                JOIN lesson.groups chosenGroup
                JOIN FETCH lesson.subject subject
                JOIN FETCH lesson.teacher teacher
                JOIN FETCH teacher.user teacherUser
                JOIN FETCH lesson.room room
                JOIN FETCH lesson.timeSlot timeSlot
                JOIN FETCH lesson.groups lessonGroup
                JOIN FETCH lessonGroup.faculty faculty
            WHERE chosenGroup.id = :groupId
                AND lesson.date BETWEEN :firstDay AND :lastDay
            ORDER BY lesson.date, timeSlot.pairNumber
            """)
    List<Lesson> findAllByGroupIdInPeriod(Long groupId, LocalDate firstDay, LocalDate lastDay);

    @Query("""
            SELECT lesson
            FROM Lesson lesson
                JOIN FETCH lesson.subject subject
                JOIN FETCH lesson.teacher teacher
                JOIN FETCH teacher.user teacherUser
                JOIN FETCH lesson.room room
                JOIN FETCH lesson.timeSlot timeSlot
                JOIN FETCH lesson.groups lessonGroup
                JOIN FETCH lessonGroup.faculty faculty
            WHERE teacher.id = :teacherId
                AND lesson.date BETWEEN :firstDay AND :lastDay
            ORDER BY lesson.date, timeSlot.pairNumber
            """)
    List<Lesson> findAllByTeacherIdInPeriod(Long teacherId, LocalDate firstDay, LocalDate lastDay);

    @Query("""
            SELECT lesson
            FROM Lesson lesson
                JOIN FETCH lesson.subject subject
                JOIN FETCH lesson.teacher teacher
                JOIN FETCH teacher.user teacherUser
                JOIN FETCH lesson.room room
                JOIN FETCH lesson.timeSlot timeSlot
                JOIN FETCH lesson.groups lessonGroup
                JOIN FETCH lessonGroup.faculty faculty
            WHERE lesson.date = :lessonDate
                AND timeSlot.id = :timeSlotId
                AND lesson.cancelled = FALSE
                AND (teacher.id = :teacherId
                    OR room.id = :roomId
                    OR EXISTS (
                        SELECT 1
                        FROM Lesson groupLesson
                            JOIN groupLesson.groups busyGroup
                        WHERE groupLesson = lesson
                            AND busyGroup.id IN :groupIds
                    ))
            ORDER BY lesson.id
            """)
    List<Lesson> findAllConflicting(LocalDate lessonDate, Long timeSlotId, Long teacherId, Long roomId,
                                    Set<Long> groupIds);

    boolean existsBySubjectId(Long subjectId);

    boolean existsByTeacherId(Long teacherId);

    @Query("""
            SELECT EXISTS (
                SELECT 1
                FROM Lesson lesson
                    JOIN lesson.teacher teacher
                WHERE teacher.user.id = :userId
                    AND lesson.date >= :today
                    AND lesson.cancelled = FALSE
            )
            """)
    boolean existsFutureByTeacherUserId(Long userId, LocalDate today);

    @Query("""
            SELECT EXISTS (
                SELECT 1
                FROM Lesson lesson
                    JOIN lesson.groups lessonGroup
                WHERE lessonGroup.id = :groupId
            )
            """)
    boolean existsByGroupId(Long groupId);

}
