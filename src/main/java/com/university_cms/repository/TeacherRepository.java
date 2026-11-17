package com.university_cms.repository;

import com.university_cms.dto.row.TeacherRow;
import com.university_cms.model.Teacher;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface TeacherRepository extends JpaRepository<Teacher, Long> {

    Optional<Teacher> findByUserId(Long userId);

    @Query("""
            SELECT teacher.id, user.firstName, user.lastName, user.email, department.name, user.active
            FROM Teacher teacher
                JOIN teacher.user user
                JOIN teacher.department department
            ORDER BY user.lastName, user.firstName
            """)
    List<TeacherRow> findAllRows();

}
