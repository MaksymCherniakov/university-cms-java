package com.university_cms.service.sampledata;

import com.university_cms.model.Department;
import com.university_cms.model.Role;
import com.university_cms.model.Teacher;
import com.university_cms.model.User;
import com.university_cms.repository.TeacherRepository;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Sample teachers with their user accounts (role TEACHER), spread over all departments.
 */
@Component
@Profile("create-sample-data")
public class TeacherSampleData {

    private static final String TEACHER_ROLE = "TEACHER";

    private static final List<TeacherData> TEACHERS = List.of(
            new TeacherData("Ivan", "Petrenko", DepartmentSampleData.SOFTWARE_ENGINEERING),
            new TeacherData("Oksana", "Kovalenko", DepartmentSampleData.SOFTWARE_ENGINEERING),
            new TeacherData("Andrii", "Melnyk", DepartmentSampleData.COMPUTER_SCIENCE),
            new TeacherData("Iryna", "Bondarenko", DepartmentSampleData.COMPUTER_SCIENCE),
            new TeacherData("Taras", "Shevchuk", DepartmentSampleData.FINANCE),
            new TeacherData("Nataliia", "Kravets", DepartmentSampleData.MARKETING));

    private final SampleUsers       sampleUsers;
    private final TeacherRepository teacherRepository;

    public TeacherSampleData(SampleUsers sampleUsers, TeacherRepository teacherRepository) {
        this.sampleUsers       = sampleUsers;
        this.teacherRepository = teacherRepository;
    }

    public List<Teacher> create(List<Department> departmentList) {

        Map<String, Department> departments = departmentList.stream()
                .collect(Collectors.toMap(department -> department.getName(), department -> department));

        Role teacherRole = sampleUsers.findRole(TEACHER_ROLE);

        List<User>    users    = new ArrayList<>();
        List<Teacher> teachers = new ArrayList<>();

        for (TeacherData teacherData : TEACHERS) {

            User user = sampleUsers.newUser(teacherData.firstName(), teacherData.lastName(), teacherRole);

            Teacher teacher = new Teacher();
            teacher.setUser(user);
            teacher.setDepartment(departments.get(teacherData.department()));

            users.add(user);

            teachers.add(teacher);

        }

        sampleUsers.saveAll(users);

        teacherRepository.saveAll(teachers);

        return teachers;

    }

    private record TeacherData(String firstName, String lastName, String department) {
    }

}
