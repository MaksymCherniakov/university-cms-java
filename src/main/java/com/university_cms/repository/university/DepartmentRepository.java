package com.university_cms.repository.university;

import com.university_cms.model.university.Department;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface DepartmentRepository extends JpaRepository<Department, Long> {

    /**
     * All departments in the given order, with their faculty.
     * The entity graph loads the faculty in the same query, so there is no extra query per department.
     */
    @Override
    @EntityGraph(attributePaths = {"faculty"})
    List<Department> findAll(Sort sort);

}
