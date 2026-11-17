package com.university_cms.repository;

import com.university_cms.dto.row.DepartmentRow;
import com.university_cms.model.Department;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface DepartmentRepository extends JpaRepository<Department, Long> {

    /**
     * All departments for the department table with the names of their faculties, sorted by faculty and then by
     * department name. The faculty is joined in the same query, so there is one query for all rows.
     * Spring Data turns the selected fields into a DepartmentRow, so the order of the fields must match
     * the order of the DepartmentRow constructor parameters.
     */
    @Query("""
            SELECT department.id, department.name, faculty.name
            FROM Department department
                JOIN department.faculty faculty
            ORDER BY faculty.name, department.name
            """)
    List<DepartmentRow> findAllRows();

}
