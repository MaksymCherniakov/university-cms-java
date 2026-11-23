package com.university_cms.service.sampledata;

import com.university_cms.dto.sampledata.SampleData.SubjectData;
import com.university_cms.model.university.Department;
import com.university_cms.model.university.Subject;
import com.university_cms.repository.university.SubjectRepository;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Creates the subjects of sample-data.json. A subject refers to its department by the department name.
 */
@Component
@Profile("create-sample-data")
public class SubjectSampleData {

    private final SubjectRepository subjectRepository;

    public SubjectSampleData(SubjectRepository subjectRepository) {
        this.subjectRepository = subjectRepository;
    }

    public List<Subject> create(List<SubjectData> subjectDataList, List<Department> departments) {

        Map<String, Department> departmentsByName = departments.stream()
                .collect(Collectors.toMap(Department::getName, department -> department));

        List<Subject> subjects = subjectDataList.stream()
                .map(subjectData -> {
                    Department department = Objects.requireNonNull(departmentsByName.get(subjectData.department()),
                            "sample-data.json: no department " + subjectData.department());
                    return new Subject(subjectData.name(), subjectData.code(), department);
                })
                .toList();

        subjectRepository.saveAll(subjects);

        return subjects;

    }

}
