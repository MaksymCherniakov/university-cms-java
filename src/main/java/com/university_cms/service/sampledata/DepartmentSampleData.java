package com.university_cms.service.sampledata;

import com.university_cms.dto.sampledata.SampleData.DepartmentData;
import com.university_cms.model.university.Department;
import com.university_cms.model.university.Faculty;
import com.university_cms.repository.university.DepartmentRepository;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Creates the departments of sample-data.json. A department refers to its faculty by the faculty short name.
 */
@Component
@Profile("create-sample-data")
public class DepartmentSampleData {

    private final DepartmentRepository departmentRepository;

    public DepartmentSampleData(DepartmentRepository departmentRepository) {
        this.departmentRepository = departmentRepository;
    }

    public List<Department> create(List<DepartmentData> departmentDataList, List<Faculty> faculties) {

        Map<String, Faculty> facultiesByShortName = faculties.stream()
                .collect(Collectors.toMap(Faculty::getShortName, faculty -> faculty));

        List<Department> departments = departmentDataList.stream()
                .map(departmentData -> {
                    Faculty faculty = Objects.requireNonNull(facultiesByShortName.get(departmentData.faculty()),
                            "sample-data.json: no faculty " + departmentData.faculty());
                    return new Department(departmentData.name(), faculty);
                })
                .toList();

        departmentRepository.saveAll(departments);

        return departments;

    }

}
