package com.university_cms.repository.university;

import com.university_cms.model.university.Subject;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SubjectRepository extends JpaRepository<Subject, Long> {

    /**
     * All subjects in the given order, with their department.
     * The entity graph loads the department in the same query, so there is no extra query per subject.
     */
    @Override
    @EntityGraph(attributePaths = {"department"})
    List<Subject> findAll(Sort sort);

    @Query("""
            SELECT DISTINCT subject
            FROM Lesson lesson
                JOIN lesson.subject subject
                JOIN FETCH subject.department department
                JOIN lesson.groups lessonGroup
            WHERE lessonGroup.id = :groupId
            ORDER BY subject.name
            """)
    List<Subject> findAllByGroupId(Long groupId);

}
