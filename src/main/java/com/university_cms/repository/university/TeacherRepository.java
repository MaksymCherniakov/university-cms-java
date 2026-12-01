package com.university_cms.repository.university;

import com.university_cms.model.university.Teacher;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface TeacherRepository extends JpaRepository<Teacher, Long> {

    Optional<Teacher> findByUserId(Long userId);

    @Override
    @EntityGraph(attributePaths = {"user", "department"})
    List<Teacher> findAll(Sort sort);

    @EntityGraph(attributePaths = {"user", "department"})
    Optional<Teacher> findWithUserAndDepartmentById(Long id);

    @Query("""
            SELECT teacher
            FROM Teacher teacher
                JOIN FETCH teacher.user teacherUser
                JOIN FETCH teacher.department department
            WHERE teacherUser.active = TRUE
            ORDER BY teacherUser.lastName, teacherUser.firstName, teacher.id
            """)
    List<Teacher> findAllActive();

}
