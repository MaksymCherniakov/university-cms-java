package com.university_cms.service;

import com.university_cms.dto.row.TeacherRow;
import com.university_cms.model.Teacher;
import com.university_cms.model.User;
import com.university_cms.repository.TeacherRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * A teacher profile is created together with the account, so here it is only read.
 */
@Service
@Transactional(readOnly = true)
public class TeacherService {

    private final TeacherRepository teacherRepository;

    public TeacherService(TeacherRepository teacherRepository) {
        this.teacherRepository = teacherRepository;
    }

    public List<Teacher> findAll() {
        return teacherRepository.findAll();
    }

    public List<TeacherRow> findAllRows() {
        return teacherRepository.findAll(Sort.by("user.lastName", "user.firstName")).stream()
                .map(TeacherService::toRow)
                .toList();
    }

    private static TeacherRow toRow(Teacher teacher) {

        User user = teacher.getUser();

        return new TeacherRow(teacher.getId(), user.getFirstName(), user.getLastName(), user.getEmail(),
                teacher.getDepartment().getName(), user.isActive());

    }

    public Teacher findById(Long id) {
        return teacherRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Teacher %d not found".formatted(id)));
    }

}
