package com.university_cms.repository.university;

import com.university_cms.model.university.Group;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface GroupRepository extends JpaRepository<Group, Long> {

    /**
     * All groups in the given order, with their faculty and students.
     * The students are loaded only to count them in the group table; the entity graph loads them in the same query.
     */
    @Override
    @EntityGraph(attributePaths = {"faculty", "students"})
    List<Group> findAll(Sort sort);

    @EntityGraph(attributePaths = {"faculty"})
    Optional<Group> findWithFacultyById(Long id);

    boolean existsByFacultyIdAndName(Long facultyId, String name);

    @Query("""
            SELECT EXISTS (
                SELECT 1
                FROM Group studentGroup
                WHERE studentGroup.faculty.id = :facultyId
                    AND studentGroup.name = :name
                    AND studentGroup.id <> :excludedGroupId
            )
            """)
    boolean existsByFacultyIdAndNameAndIdNot(Long facultyId, String name, Long excludedGroupId);

}
