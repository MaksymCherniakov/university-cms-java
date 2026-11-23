package com.university_cms.service.university;

import com.university_cms.dto.form.university.DepartmentForm;
import com.university_cms.dto.row.university.DepartmentRow;
import com.university_cms.model.university.Department;
import com.university_cms.model.university.Faculty;
import com.university_cms.repository.university.DepartmentRepository;
import com.university_cms.repository.university.FacultyRepository;
import com.university_cms.service.mapper.university.DepartmentMapper;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class DepartmentService {

    private final DepartmentRepository  departmentRepository;
    private final FacultyRepository     facultyRepository;
    private final DepartmentMapper      departmentMapper;

    public DepartmentService(DepartmentRepository departmentRepository, FacultyRepository facultyRepository,
                             DepartmentMapper departmentMapper) {
        this.departmentRepository   = departmentRepository;
        this.facultyRepository      = facultyRepository;
        this.departmentMapper       = departmentMapper;
    }

    public List<Department> findAll() {
        return departmentRepository.findAll();
    }

    public List<DepartmentRow> findAllRows() {
        return departmentRepository.findAll(Sort.by("faculty.name", "name")).stream()
                .map(DepartmentService::toRow)
                .toList();
    }

    private static DepartmentRow toRow(Department department) {
        return new DepartmentRow(department.getId(), department.getName(), department.getFaculty().getName());
    }

    public Department findById(Long id) {
        return departmentRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Department %d not found".formatted(id)));
    }

    @Transactional
    public Department create(DepartmentForm form) {

        Department department = new Department(form.getName(), findFaculty(form.getFacultyId()));

        return departmentRepository.save(department);

    }

    @Transactional
    public Department update(Long id, DepartmentForm form) {

        Department department = findById(id);

        departmentMapper.update(form, findFaculty(form.getFacultyId()), department);

        return department;

    }

    /** Fails with DataIntegrityViolationException if teachers or subjects still refer to the department. */
    @Transactional
    public void deleteById(Long id) {
        departmentRepository.deleteById(id);
    }

    private Faculty findFaculty(Long facultyId) {
        return facultyRepository.findById(facultyId)
                .orElseThrow(() -> new EntityNotFoundException("Faculty %d not found".formatted(facultyId)));
    }

}
