package com.university_cms.service.sampledata;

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
import java.util.stream.Collectors;

/**
 * Sample students with their user accounts (role STUDENT): five in every group, one student who is not in a group
 * yet (SPEC US-16) and one deactivated student (a graduate).
 */
@Component
@Profile("create-sample-data")
public class StudentSampleData {

    private static final String STUDENT_ROLE = "STUDENT";

    /**
     * Every sample student with the group (as "FIT-107", or null when the student is not in a group yet) and
     * whether the account is active. Every name is different, so every email is different too.
     */
    private static final List<StudentData> STUDENTS = List.of(
            new StudentData("Olena", "Shevchenko", "FIT-107", true),
            new StudentData("Petro", "Bondar", "FIT-107", true),
            new StudentData("Mariia", "Tkachenko", "FIT-107", true),
            new StudentData("Dmytro", "Kravchenko", "FIT-107", true),
            new StudentData("Sofiia", "Oliinyk", "FIT-107", true),

            new StudentData("Maksym", "Lysenko", "FIT-108", true),
            new StudentData("Anna", "Moroz", "FIT-108", true),
            new StudentData("Yurii", "Savchenko", "FIT-108", true),
            new StudentData("Kateryna", "Rudenko", "FIT-108", true),
            new StudentData("Bohdan", "Pavlenko", "FIT-108", true),

            new StudentData("Iryna", "Klymenko", "FIT-207", true),
            new StudentData("Vasyl", "Marchenko", "FIT-207", true),
            new StudentData("Yuliia", "Hnatiuk", "FIT-207", true),
            new StudentData("Oleh", "Boiko", "FIT-207", true),
            new StudentData("Daryna", "Kovalchuk", "FIT-207", true),

            new StudentData("Artem", "Zinchenko", "ECO-101", true),
            new StudentData("Viktoriia", "Polishchuk", "ECO-101", true),
            new StudentData("Roman", "Kuzmenko", "ECO-101", true),
            new StudentData("Alina", "Sydorenko", "ECO-101", true),
            new StudentData("Serhii", "Levchenko", "ECO-101", true),

            new StudentData("Khrystyna", "Karpenko", "ECO-201", true),
            new StudentData("Mykola", "Vasylenko", "ECO-201", true),
            new StudentData("Tetiana", "Ponomarenko", "ECO-201", true),
            new StudentData("Andrii", "Stepanenko", "ECO-201", true),
            // A graduate: the account is deactivated, the group stays for history.
            new StudentData("Liliia", "Fedorenko", "ECO-201", false),

            // Just registered and not in a group yet (SPEC US-16).
            new StudentData("Ihor", "Tymoshenko", null, true));

    private final SampleUsers       sampleUsers;
    private final StudentRepository studentRepository;

    public StudentSampleData(SampleUsers sampleUsers, StudentRepository studentRepository) {
        this.sampleUsers       = sampleUsers;
        this.studentRepository = studentRepository;
    }

    public List<Student> create(List<Group> groupList) {

        // Map "FIT-107 -> group", so a group can be taken by its name.
        Map<String, Group> groups = groupList.stream()
                .collect(Collectors.toMap(
                        group -> group.getFaculty().getShortName() + "-" + group.getName(),
                        group -> group));

        Role studentRole = sampleUsers.findRole(STUDENT_ROLE);

        List<User>    users    = new ArrayList<>();
        List<Student> students = new ArrayList<>();

        for (StudentData studentData : STUDENTS) {

            User user = sampleUsers.newUser(studentData.firstName(), studentData.lastName(), studentRole);
            user.setActive(studentData.active());

            Student student = new Student();
            student.setUser(user);

            if (studentData.groupName() != null) {
                groups.get(studentData.groupName()).addStudent(student);
            }

            users.add(user);
            students.add(student);
        }

        sampleUsers.saveAll(users);
        studentRepository.saveAll(students);

        return students;

    }

    private record StudentData(String firstName, String lastName, String groupName, boolean active) {
    }

}
