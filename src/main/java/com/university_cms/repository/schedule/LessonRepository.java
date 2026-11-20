package com.university_cms.repository.schedule;

import com.university_cms.model.schedule.Lesson;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface LessonRepository extends JpaRepository<Lesson, Long> {

    /**
     * All lessons in the given order, with everything the lesson table shows: subject, teacher and their user account,
     * room, pair, groups and their faculties. The entity graph loads these links in the same query,
     * so there is no extra query per lesson.
     */
    @Override
    @EntityGraph(attributePaths = {
            "subject", "teacher", "teacher.user", "room", "timeSlot", "groups", "groups.faculty"})
    List<Lesson> findAll(Sort sort);

}
