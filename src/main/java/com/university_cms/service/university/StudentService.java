package com.university_cms.service.university;

import com.university_cms.dto.row.university.StudentRow;
import com.university_cms.model.university.Group;
import com.university_cms.model.university.Student;
import com.university_cms.model.user.User;
import com.university_cms.repository.university.StudentRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * A student profile is created together with the account (registration), so here it is only read.
 */
@Service
@Transactional(readOnly = true)
public class StudentService {

    private final StudentRepository studentRepository;

    public StudentService(StudentRepository studentRepository) {
        this.studentRepository = studentRepository;
    }

    public List<Student> findAll() {
        return studentRepository.findAll();
    }

    public List<StudentRow> findAllRows() {
        return studentRepository.findAll(Sort.by("user.lastName", "user.firstName")).stream()
                .map(StudentService::toRow)
                .toList();
    }

    public Student findById(Long id) {
        return studentRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Student %d not found".formatted(id)));
    }

    /**
     * Turns a student entity into a row of the student table. A student may have no group yet.
     * Package-private: GroupService uses it for the students of the group page.
     */
    static StudentRow toRow(Student student) {

        User  user  = student.getUser();
        Group group = student.getGroup();

        String facultyShortName = group == null ? null : group.getFaculty().getShortName();
        String groupName        = group == null ? null : group.getName();

        return new StudentRow(student.getId(), user.getFirstName(), user.getLastName(), user.getEmail(),
                facultyShortName, groupName, user.isActive());

    }

}
