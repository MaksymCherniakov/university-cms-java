package com.university_cms.repository.university;

import com.university_cms.model.university.Student;
import org.springframework.data.domain.Sort;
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
     * All students in the given order, with their user account, group and faculty.
     * The entity graph loads these links in the same query, so there is no extra query per student.
     */
    @Override
    @EntityGraph(attributePaths = {"user", "group", "group.faculty"})
    List<Student> findAll(Sort sort);

    @Query("""
            SELECT student
            FROM Student student
                JOIN FETCH student.user user
            WHERE student.group.id = :groupId
            ORDER BY user.lastName, user.firstName
            """)
    List<Student> findAllByGroupIdWithUser(Long groupId);

    @Query("""
            SELECT student
            FROM Student student
                JOIN FETCH student.user user
                LEFT JOIN FETCH student.group studentGroup
                LEFT JOIN FETCH studentGroup.faculty faculty
            WHERE user.active = TRUE
                AND (studentGroup IS NULL OR studentGroup.id <> :groupId)
            ORDER BY user.lastName, user.firstName
            """)
    List<Student> findAllActiveNotInGroup(Long groupId);

    @EntityGraph(attributePaths = {"user", "group"})
    Optional<Student> findWithUserAndGroupById(Long id);

    boolean existsByGroupId(Long groupId);

}
