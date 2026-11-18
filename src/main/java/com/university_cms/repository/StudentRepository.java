package com.university_cms.repository;

import com.university_cms.model.Student;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface StudentRepository extends JpaRepository<Student, Long> {

    Optional<Student> findByUserId(Long userId);

    /**
     * All students with their user account, group and faculty, sorted by name.
     * The entity graph loads these links in the same query, so there is no extra query per student.
     */
    @EntityGraph(attributePaths = {"user", "group", "group.faculty"})
    @Query("""
            SELECT student
            FROM Student student
            ORDER BY student.user.lastName, student.user.firstName
            """)
    List<Student> findAllWithUserAndGroup();

}
