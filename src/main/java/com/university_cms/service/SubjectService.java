package com.university_cms.service;

import com.university_cms.dto.form.SubjectForm;
import com.university_cms.dto.row.SubjectRow;
import com.university_cms.model.Department;
import com.university_cms.model.Subject;
import com.university_cms.repository.DepartmentRepository;
import com.university_cms.repository.SubjectRepository;
import com.university_cms.service.mapper.SubjectMapper;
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
    private final SubjectMapper         subjectMapper;

    public SubjectService(SubjectRepository subjectRepository, DepartmentRepository departmentRepository,
                          SubjectMapper subjectMapper) {
        this.subjectRepository      = subjectRepository;
        this.departmentRepository   = departmentRepository;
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

        Subject subject = new Subject(form.getName(), form.getCode(), findDepartment(form.getDepartmentId()));

        return subjectRepository.save(subject);

    }

    @Transactional
    public Subject update(Long id, SubjectForm form) {

        Subject subject = findById(id);

        subjectMapper.update(form, findDepartment(form.getDepartmentId()), subject);

        return subject;

    }

    /** Fails with DataIntegrityViolationException if lessons still refer to the subject. */
    @Transactional
    public void deleteById(Long id) {
        subjectRepository.deleteById(id);
    }

    private Department findDepartment(Long departmentId) {
        return departmentRepository.findById(departmentId)
                .orElseThrow(() -> new EntityNotFoundException("Department %d not found".formatted(departmentId)));
    }

}
