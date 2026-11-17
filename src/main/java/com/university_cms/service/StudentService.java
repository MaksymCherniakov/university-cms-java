package com.university_cms.service;

import com.university_cms.dto.row.StudentRow;
import com.university_cms.model.Student;
import com.university_cms.repository.StudentRepository;
import jakarta.persistence.EntityNotFoundException;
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
        return studentRepository.findAllRows();
    }

    public Student findById(Long id) {
        return studentRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Student %d not found".formatted(id)));
    }

}
