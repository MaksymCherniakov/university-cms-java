package com.university_cms.repository.university;

import com.university_cms.model.university.Teacher;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface TeacherRepository extends JpaRepository<Teacher, Long> {

    Optional<Teacher> findByUserId(Long userId);

    /**
     * All teachers in the given order, with their user account and department.
     * The entity graph loads these links in the same query, so there is no extra query per teacher.
     */
    @Override
    @EntityGraph(attributePaths = {"user", "department"})
    List<Teacher> findAll(Sort sort);

}
