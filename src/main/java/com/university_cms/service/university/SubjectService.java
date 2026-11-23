package com.university_cms.service.university;

import com.university_cms.dto.form.university.SubjectForm;
import com.university_cms.dto.row.university.SubjectRow;
import com.university_cms.model.university.Department;
import com.university_cms.model.university.Subject;
import com.university_cms.repository.university.DepartmentRepository;
import com.university_cms.repository.university.SubjectRepository;
import com.university_cms.service.mapper.university.SubjectMapper;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static com.university_cms.config.SecurityConfig.HAS_ROLE_ADMIN;
import static com.university_cms.config.SecurityConfig.HAS_ROLE_OWNER;
import static com.university_cms.config.SecurityConfig.HAS_ROLE_STAFF;

@Service
@Transactional(readOnly = true)
public class SubjectService {

    private static final String CAN_CREATE  = HAS_ROLE_STAFF + " or " + HAS_ROLE_ADMIN + " or " + HAS_ROLE_OWNER;
    private static final String CAN_EDIT    = HAS_ROLE_STAFF + " or " + HAS_ROLE_ADMIN + " or " + HAS_ROLE_OWNER;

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

    /** The form of an existing subject, to show it for editing. */
    @PreAuthorize(CAN_EDIT)
    public SubjectForm findFormById(Long id) {
        return toForm(findById(id));
    }

    private static SubjectForm toForm(Subject subject) {

        SubjectForm form = new SubjectForm();
        form.setName(subject.getName());
        form.setCode(subject.getCode());
        form.setDepartmentId(subject.getDepartment().getId());

        return form;

    }

    @PreAuthorize(CAN_CREATE)
    @Transactional
    public Subject create(SubjectForm form) {

        Subject subject = new Subject(form.getName(), form.getCode(), findDepartment(form.getDepartmentId()));

        return subjectRepository.save(subject);

    }

    @PreAuthorize(CAN_EDIT)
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
