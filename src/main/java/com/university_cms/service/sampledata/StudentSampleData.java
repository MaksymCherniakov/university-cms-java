package com.university_cms.service.sampledata;

import com.university_cms.dto.sampledata.SampleData.StudentData;
import com.university_cms.model.Group;
import com.university_cms.model.Role;
import com.university_cms.model.Student;
import com.university_cms.model.User;
import com.university_cms.repository.StudentRepository;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Creates the students of sample-data.json with their user accounts (role STUDENT).
 * A student refers to the group as "FIT-107"; a student without a group (group = null) is not in a group yet.
 */
@Component
@Profile("create-sample-data")
public class StudentSampleData {

    private static final String STUDENT_ROLE = "STUDENT";

    private final SampleUsers       sampleUsers;
    private final StudentRepository studentRepository;

    public StudentSampleData(SampleUsers sampleUsers, StudentRepository studentRepository) {
        this.sampleUsers       = sampleUsers;
        this.studentRepository = studentRepository;
    }

    public List<Student> create(List<StudentData> studentDataList, List<Group> groupList) {

        // Map "FIT-107 -> group", so a group can be taken by its name.
        Map<String, Group> groups = groupList.stream()
                .collect(Collectors.toMap(
                        group -> group.getFaculty().getShortName() + "-" + group.getName(),
                        group -> group));

        Role studentRole = sampleUsers.findRole(STUDENT_ROLE);

        List<User>    users    = new ArrayList<>();
        List<Student> students = new ArrayList<>();

        for (StudentData studentData : studentDataList) {

            User user = sampleUsers.newUser(studentData.firstName(), studentData.lastName(), studentRole);
            user.setActive(studentData.active());

            Student student = new Student();
            student.setUser(user);

            if (studentData.group() != null) {
                Group group = Objects.requireNonNull(groups.get(studentData.group()),
                        "sample-data.json: no group " + studentData.group());
                group.addStudent(student);
            }

            users.add(user);
            students.add(student);
        }

        sampleUsers.saveAll(users);
        studentRepository.saveAll(students);

        return students;

    }

}
