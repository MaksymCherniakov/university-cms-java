package com.university_cms.repository;

import com.university_cms.model.Student;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface StudentRepository extends JpaRepository<Student, Long> {

    Optional<Student> findByUserId(Long userId);

    /**
     * All students in the given order, with their user account, group and faculty.
     * The entity graph loads these links in the same query, so there is no extra query per student.
     */
    @Override
    @EntityGraph(attributePaths = {"user", "group", "group.faculty"})
    List<Student> findAll(Sort sort);

}
