package com.university_cms.service.university;

import com.university_cms.dto.row.university.SubjectRow;
import com.university_cms.dto.row.university.TeacherRow;
import com.university_cms.dto.view.university.TeacherWithSubjects;
import com.university_cms.model.university.Teacher;
import com.university_cms.model.user.User;
import com.university_cms.repository.university.SubjectRepository;
import com.university_cms.repository.university.TeacherRepository;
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
    private final SubjectRepository subjectRepository;

    public TeacherService(TeacherRepository teacherRepository, SubjectRepository subjectRepository) {
        this.teacherRepository = teacherRepository;
        this.subjectRepository = subjectRepository;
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

    public TeacherWithSubjects findWithSubjects(Long id) {

        Teacher teacher = teacherRepository.findWithUserAndDepartmentById(id)
                .orElseThrow(() -> new EntityNotFoundException("Teacher %d not found".formatted(id)));

        List<SubjectRow> subjects = subjectRepository.findAllByTeacherId(id).stream()
                .map(SubjectService::toRow)
                .toList();

        User user = teacher.getUser();

        return new TeacherWithSubjects(teacher.getId(), user.getFirstName(), user.getLastName(), user.getEmail(),
                teacher.getDepartment().getName(), user.isActive(), subjects);

    }

    public Teacher findById(Long id) {
        return teacherRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Teacher %d not found".formatted(id)));
    }

}
