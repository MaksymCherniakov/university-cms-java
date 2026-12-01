package com.university_cms.repository.schedule;

import com.university_cms.model.schedule.Lesson;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface LessonRepository extends JpaRepository<Lesson, Long> {

    @Override
    @EntityGraph(attributePaths = {
            "subject", "teacher", "teacher.user", "room", "timeSlot", "groups", "groups.faculty"})
    List<Lesson> findAll(Sort sort);

    boolean existsBySubjectId(Long subjectId);

    boolean existsByTeacherId(Long teacherId);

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
