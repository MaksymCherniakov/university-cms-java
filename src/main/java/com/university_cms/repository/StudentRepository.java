package com.university_cms.repository;

import com.university_cms.dto.row.StudentRow;
import com.university_cms.model.Student;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface StudentRepository extends JpaRepository<Student, Long> {

    Optional<Student> findByUserId(Long userId);

    @Query("""
            SELECT student.id, user.firstName, user.lastName, user.email, faculty.shortName, studentGroup.name,
                   user.active
            FROM Student student
                JOIN student.user user
                LEFT JOIN student.group studentGroup
                LEFT JOIN studentGroup.faculty faculty
            ORDER BY user.lastName, user.firstName
            """)
    List<StudentRow> findAllRows();

}
