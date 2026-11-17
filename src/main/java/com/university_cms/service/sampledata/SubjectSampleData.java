package com.university_cms.service.sampledata;

import com.university_cms.model.Department;
import com.university_cms.model.Subject;
import com.university_cms.repository.SubjectRepository;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Sample subjects: two in every department.
 */
@Component
@Profile("create-sample-data")
public class SubjectSampleData {

    private final SubjectRepository subjectRepository;

    public SubjectSampleData(SubjectRepository subjectRepository) {
        this.subjectRepository = subjectRepository;
    }

    public List<Subject> create(List<Department> departments) {

        Map<String, Department> departmentsByName = departments.stream()
                .collect(Collectors.toMap(Department::getName, Function.identity()));

        Department softwareEngineering = departmentsByName.get(DepartmentSampleData.SOFTWARE_ENGINEERING);
        Department computerScience     = departmentsByName.get(DepartmentSampleData.COMPUTER_SCIENCE);
        Department finance             = departmentsByName.get(DepartmentSampleData.FINANCE);
        Department marketing           = departmentsByName.get(DepartmentSampleData.MARKETING);

        List<Subject> subjects = List.of(
                subject("SE-101", "Programming Basics", softwareEngineering),
                subject("SE-201", "Databases", softwareEngineering),
                subject("CS-101", "Discrete Mathematics", computerScience),
                subject("CS-201", "Algorithms", computerScience),
                subject("FIN-101", "Accounting", finance),
                subject("FIN-201", "Financial Analysis", finance),
                subject("MKT-101", "Marketing Basics", marketing),
                subject("MKT-201", "Digital Marketing", marketing));

        subjectRepository.saveAll(subjects);

        return subjects;

    }

    private static Subject subject(String code, String name, Department department) {

        Subject subject = new Subject();
        subject.setCode(code);
        subject.setName(name);
        subject.setDepartment(department);

        return subject;

    }

}
