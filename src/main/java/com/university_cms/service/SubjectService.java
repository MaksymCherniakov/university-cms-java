package com.university_cms.service;

import com.university_cms.dto.form.SubjectForm;
import com.university_cms.dto.row.SubjectRow;
import com.university_cms.model.Department;
import com.university_cms.model.Subject;
import com.university_cms.repository.DepartmentRepository;
import com.university_cms.repository.SubjectRepository;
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

    public SubjectService(SubjectRepository subjectRepository, DepartmentRepository departmentRepository) {
        this.subjectRepository      = subjectRepository;
        this.departmentRepository   = departmentRepository;
    }

    public List<Subject> findAll() {
        return subjectRepository.findAll();
    }

    public List<SubjectRow> findAllRows() {
        return subjectRepository.findAll(Sort.by("name")).stream()
                .map(SubjectService::toRow)
                .toList();
    }

    private static SubjectRow toRow(Subject subject) {
        return new SubjectRow(subject.getId(), subject.getCode(), subject.getName(),
                subject.getDepartment().getName());
    }

    public Subject findById(Long id) {
        return subjectRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Subject %d not found".formatted(id)));
    }

    @Transactional
    public Subject create(SubjectForm form) {

        Subject subject = new Subject();

        copyFormToEntity(subject, form);

        return subjectRepository.save(subject);

    }

    @Transactional
    public Subject update(Long id, SubjectForm form) {

        Subject subject = findById(id);

        copyFormToEntity(subject, form);

        return subject;

    }

    /** Fails with DataIntegrityViolationException if lessons still refer to the subject. */
    @Transactional
    public void deleteById(Long id) {
        subjectRepository.deleteById(id);
    }

    private void copyFormToEntity(Subject subject, SubjectForm form) {

        Department department = departmentRepository.findById(form.getDepartmentId())
                .orElseThrow(() -> new EntityNotFoundException(
                        "Department %d not found".formatted(form.getDepartmentId())));

        subject.setName(form.getName());
        subject.setCode(form.getCode());
        subject.setDepartment(department);

    }

}
