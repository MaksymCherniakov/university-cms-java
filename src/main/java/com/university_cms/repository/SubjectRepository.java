package com.university_cms.repository;

import com.university_cms.dto.row.SubjectRow;
import com.university_cms.model.Subject;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SubjectRepository extends JpaRepository<Subject, Long> {

    /**
     * All subjects for the subject table with the names of their departments, sorted by subject name.
     * The department is joined in the same query, so there is one query for all rows.
     * Spring Data turns the selected fields into a SubjectRow, so the order of the fields must match
     * the order of the SubjectRow constructor parameters.
     */
    @Query("""
            SELECT subject.id, subject.code, subject.name, department.name
            FROM Subject subject
                JOIN subject.department department
            ORDER BY subject.name
            """)
    List<SubjectRow> findAllRows();

}
