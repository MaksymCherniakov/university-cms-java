package com.university_cms.service;

import com.university_cms.dto.form.DepartmentForm;
import com.university_cms.dto.row.DepartmentRow;
import com.university_cms.model.Department;
import com.university_cms.model.Faculty;
import com.university_cms.repository.DepartmentRepository;
import com.university_cms.repository.FacultyRepository;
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

    public DepartmentService(DepartmentRepository departmentRepository, FacultyRepository facultyRepository) {
        this.departmentRepository   = departmentRepository;
        this.facultyRepository      = facultyRepository;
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

        Department department = new Department();

        copyFormToEntity(department, form);

        return departmentRepository.save(department);

    }

    @Transactional
    public Department update(Long id, DepartmentForm form) {

        Department department = findById(id);

        copyFormToEntity(department, form);

        return department;

    }

    /** Fails with DataIntegrityViolationException if teachers or subjects still refer to the department. */
    @Transactional
    public void deleteById(Long id) {
        departmentRepository.deleteById(id);
    }

    private void copyFormToEntity(Department department, DepartmentForm form) {

        Faculty faculty = facultyRepository.findById(form.getFacultyId())
                .orElseThrow(() -> new EntityNotFoundException("Faculty %d not found".formatted(form.getFacultyId())));

        department.setName(form.getName());
        department.setFaculty(faculty);

    }

}
