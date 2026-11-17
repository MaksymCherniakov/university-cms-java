package com.university_cms.service.sampledata;

import com.university_cms.model.Department;
import com.university_cms.model.Faculty;
import com.university_cms.repository.DepartmentRepository;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Sample departments: two in every faculty.
 */
@Component
@Profile("create-sample-data")
public class DepartmentSampleData {

    static final String SOFTWARE_ENGINEERING = "Software Engineering";
    static final String COMPUTER_SCIENCE     = "Computer Science";
    static final String FINANCE              = "Finance";
    static final String MARKETING            = "Marketing";

    private final DepartmentRepository departmentRepository;

    public DepartmentSampleData(DepartmentRepository departmentRepository) {
        this.departmentRepository = departmentRepository;
    }

    public List<Department> create(List<Faculty> faculties) {

        Map<String, Faculty> facultiesByShortName = faculties.stream()
                .collect(Collectors.toMap(Faculty::getShortName, Function.identity()));

        Faculty fit = facultiesByShortName.get(FacultySampleData.FIT);
        Faculty eco = facultiesByShortName.get(FacultySampleData.ECO);

        List<Department> departments = List.of(
                department(SOFTWARE_ENGINEERING, fit),
                department(COMPUTER_SCIENCE, fit),
                department(FINANCE, eco),
                department(MARKETING, eco));

        departmentRepository.saveAll(departments);

        return departments;

    }

    private static Department department(String name, Faculty faculty) {

        Department department = new Department();
        department.setName(name);
        department.setFaculty(faculty);

        return department;

    }

}
