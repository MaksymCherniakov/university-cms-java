package com.university_cms.service.university;

import com.university_cms.dto.form.university.SubjectForm;
import com.university_cms.dto.row.university.PublicCourseRow;
import com.university_cms.dto.row.university.SubjectRow;
import com.university_cms.exception.university.SubjectInUseException;
import com.university_cms.model.university.Department;
import com.university_cms.model.university.Subject;
import com.university_cms.repository.schedule.LessonRepository;
import com.university_cms.repository.university.DepartmentRepository;
import com.university_cms.repository.university.SubjectRepository;
import com.university_cms.service.mapper.university.SubjectMapper;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class SubjectService {

    private final SubjectRepository     subjectRepository;
    private final DepartmentRepository  departmentRepository;
    private final LessonRepository      lessonRepository;
    private final SubjectMapper         subjectMapper;

    public SubjectService(SubjectRepository subjectRepository, DepartmentRepository departmentRepository,
                          LessonRepository lessonRepository, SubjectMapper subjectMapper) {
        this.subjectRepository      = subjectRepository;
        this.departmentRepository   = departmentRepository;
        this.lessonRepository       = lessonRepository;
        this.subjectMapper          = subjectMapper;
    }

    public List<Subject> findAll() {
        return subjectRepository.findAll();
    }

    public List<SubjectRow> findAllRows() {
        return subjectRepository.findAll(Sort.by("name")).stream()
                .map(SubjectService::toRow)
                .toList();
    }

    public List<PublicCourseRow> findAllPublicCourses() {
        return subjectRepository.findAll(Sort.by("name")).stream()
                .map(SubjectService::toPublicCourse)
                .toList();
    }

    private static PublicCourseRow toPublicCourse(Subject subject) {
        return new PublicCourseRow(subject.getCode(), subject.getName(), subject.getDepartment().getName());
    }

    static SubjectRow toRow(Subject subject) {
        return new SubjectRow(subject.getId(), subject.getCode(), subject.getName(),
                subject.getDepartment().getId(), subject.getDepartment().getName());
    }

    public Subject findById(Long id) {
        return subjectRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Subject %d not found".formatted(id)));
    }

    @Transactional
    public Subject create(SubjectForm form) {

        Subject subject = new Subject(form.getName(), form.getCode(), findDepartment(form.getDepartmentId()));

        return subjectRepository.save(subject);

    }

    @Transactional
    public Subject update(Long id, SubjectForm form) {

        Subject subject = findById(id);

        subjectMapper.update(form, findDepartment(form.getDepartmentId()), subject);

        return subject;

    }

    @Transactional
    public void deleteById(Long id) {

        Subject subject = findById(id);

        if (lessonRepository.existsBySubjectId(id)) {
            throw new SubjectInUseException(id);
        }

        subjectRepository.delete(subject);

    }

    private Department findDepartment(Long departmentId) {
        return departmentRepository.findById(departmentId)
                .orElseThrow(() -> new EntityNotFoundException("Department %d not found".formatted(departmentId)));
    }

}
