package com.university_cms.repository;

import com.university_cms.dto.row.GroupRow;
import com.university_cms.model.Group;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface GroupRepository extends JpaRepository<Group, Long> {

    @Query("""
            SELECT studentGroup.id, faculty.shortName, studentGroup.name, faculty.name, COUNT(student)
            FROM Group studentGroup
                JOIN studentGroup.faculty faculty
                LEFT JOIN studentGroup.students student
            GROUP BY studentGroup.id, faculty.shortName, studentGroup.name, faculty.name
            ORDER BY faculty.shortName, studentGroup.name
            """)
    List<GroupRow> findAllRows();

}
