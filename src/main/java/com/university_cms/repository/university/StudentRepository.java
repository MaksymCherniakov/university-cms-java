package com.university_cms.repository.university;

import com.university_cms.model.university.Student;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface StudentRepository extends JpaRepository<Student, Long> {

    Optional<Student> findByUserId(Long userId);

    @Query("""
            SELECT student
            FROM Student student
                JOIN FETCH student.user user
                LEFT JOIN FETCH student.group studentGroup
                LEFT JOIN FETCH studentGroup.faculty faculty
            WHERE user.email = :email
            """)
    Optional<Student> findWithGroupByUserEmail(String email);

    @Override
    @EntityGraph(attributePaths = {"user", "group", "group.faculty"})
    Page<Student> findAll(Pageable pageable);

    @EntityGraph(attributePaths = {"user"})
    @Query("""
            SELECT student
            FROM Student student
            WHERE student.group IS NULL
            """)
    Page<Student> findPageWithoutGroup(Pageable pageable);

    @EntityGraph(attributePaths = {"user", "group", "group.faculty"})
    @Query("""
            SELECT student
            FROM Student student
            WHERE student.group.id = :groupId
            """)
    Page<Student> findPageByGroupId(Long groupId, Pageable pageable);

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
