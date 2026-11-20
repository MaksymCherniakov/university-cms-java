package com.university_cms.service.sampledata;

import com.university_cms.dto.sampledata.SampleData.TeacherData;
import com.university_cms.model.university.Department;
import com.university_cms.model.university.Teacher;
import com.university_cms.model.user.Role;
import com.university_cms.model.user.User;
import com.university_cms.repository.university.TeacherRepository;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Creates the teachers of sample-data.json with their user accounts (role TEACHER).
 * A teacher refers to the department by its name.
 */
@Component
@Profile("create-sample-data")
public class TeacherSampleData {

    private static final String TEACHER_ROLE = "TEACHER";

    private final SampleUsers       sampleUsers;
    private final TeacherRepository teacherRepository;

    public TeacherSampleData(SampleUsers sampleUsers, TeacherRepository teacherRepository) {
        this.sampleUsers       = sampleUsers;
        this.teacherRepository = teacherRepository;
    }

    public List<Teacher> create(List<TeacherData> teacherDataList, List<Department> departmentList) {

        Map<String, Department> departments = departmentList.stream()
                .collect(Collectors.toMap(Department::getName, department -> department));

        Role teacherRole = sampleUsers.findRole(TEACHER_ROLE);

        List<User>    users    = new ArrayList<>();
        List<Teacher> teachers = new ArrayList<>();

        for (TeacherData teacherData : teacherDataList) {

            User user = sampleUsers.newUser(teacherData.firstName(), teacherData.lastName(), teacherRole);

            Department department = Objects.requireNonNull(departments.get(teacherData.department()),
                    "sample-data.json: no department " + teacherData.department());

            Teacher teacher = new Teacher(user, department);

            users.add(user);
            teachers.add(teacher);
        }

        sampleUsers.saveAll(users);
        teacherRepository.saveAll(teachers);

        return teachers;

    }

}
