package com.university_cms.repository;

import com.university_cms.dto.row.FacultyRow;
import com.university_cms.model.Faculty;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface FacultyRepository extends JpaRepository<Faculty, Long> {

    /**
     * All faculties for the faculty table, sorted by name.
     * Spring Data turns the selected fields into a FacultyRow, so the order of the fields must match
     * the order of the FacultyRow constructor parameters.
     */
    @Query("""
            SELECT faculty.id, faculty.name, faculty.shortName
            FROM Faculty faculty
            ORDER BY faculty.name
            """)
    List<FacultyRow> findAllRows();

}
