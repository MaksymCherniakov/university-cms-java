package com.university_cms.service.sampledata;

import com.university_cms.dto.sampledata.SampleData;
import com.university_cms.model.schedule.Lesson;
import com.university_cms.model.schedule.Room;
import com.university_cms.model.university.Department;
import com.university_cms.model.university.Faculty;
import com.university_cms.model.university.Group;
import com.university_cms.model.university.Student;
import com.university_cms.model.university.Subject;
import com.university_cms.model.university.Teacher;
import com.university_cms.model.user.Role;
import com.university_cms.model.user.User;
import com.university_cms.repository.university.FacultyRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Fills an empty database with the sample data of src/main/resources/sample-data.json. The data lives only in that
 * file; every kind of record is created by its own *SampleData class, and this class reads the file and calls them
 * in the order of their links (a department needs its faculty, a student needs a group, a lesson needs almost
 * everything).
 * <p>
 * Idempotent: if the database already has faculties, nothing is added, so restarting the application does not
 * duplicate the data. All records are created in one transaction: if one step fails, nothing is saved.
 * <p>
 * The roles and the pair grid are not created here: they come from the Flyway migration V4.
 */
@Service
@Profile("create-sample-data")
public class SampleDataGenerator {

    private static final Logger LOGGER = LoggerFactory.getLogger(SampleDataGenerator.class);

    private static final String SAMPLE_DATA_FILE = "sample-data.json";

    private final JsonMapper           jsonMapper;
    private final FacultyRepository    facultyRepository;
    private final FacultySampleData    facultySampleData;
    private final DepartmentSampleData departmentSampleData;
    private final SubjectSampleData    subjectSampleData;
    private final RoomSampleData       roomSampleData;
    private final GroupSampleData      groupSampleData;
    private final SampleUsers          sampleUsers;
    private final TeacherSampleData    teacherSampleData;
    private final StudentSampleData    studentSampleData;
    private final LessonSampleData     lessonSampleData;
    private final String               samplePassword;

    public SampleDataGenerator(JsonMapper jsonMapper, FacultyRepository facultyRepository,
                               FacultySampleData facultySampleData, DepartmentSampleData departmentSampleData,
                               SubjectSampleData subjectSampleData, RoomSampleData roomSampleData,
                               GroupSampleData groupSampleData, SampleUsers sampleUsers,
                               TeacherSampleData teacherSampleData, StudentSampleData studentSampleData,
                               LessonSampleData lessonSampleData,
                               @Value("${sample-data.password}") String samplePassword) {

        this.jsonMapper           = jsonMapper;
        this.facultyRepository    = facultyRepository;
        this.facultySampleData    = facultySampleData;
        this.departmentSampleData = departmentSampleData;
        this.subjectSampleData    = subjectSampleData;
        this.roomSampleData       = roomSampleData;
        this.groupSampleData      = groupSampleData;
        this.sampleUsers          = sampleUsers;
        this.teacherSampleData    = teacherSampleData;
        this.studentSampleData    = studentSampleData;
        this.lessonSampleData     = lessonSampleData;
        this.samplePassword       = samplePassword;

    }

    /**
     * Adds the sample data if the database has no faculties yet.
     *
     * @param today the day the lesson dates are counted from
     * @return true if the data was added, false if the database already had data
     */
    @Transactional
    public boolean generateIfEmpty(LocalDate today) {

        if (facultyRepository.count() > 0) {
            LOGGER.info("Sample data is not generated: the database already has data");
            return false;
        }

        SampleData sampleData = readSampleData();

        List<Faculty>    faculties   = facultySampleData.create(sampleData.faculties());
        List<Department> departments = departmentSampleData.create(sampleData.departments(), faculties);
        List<Subject>    subjects    = subjectSampleData.create(sampleData.subjects(), departments);
        List<Room>       rooms       = roomSampleData.create(sampleData.rooms());
        List<Group>      groups      = groupSampleData.create(sampleData.groups(), faculties);
        List<User>       users       = sampleUsers.create(sampleData.users());
        List<Teacher>    teachers    = teacherSampleData.create(sampleData.teachers(), departments);
        List<Student>    students    = studentSampleData.create(sampleData.students(), groups);
        List<Lesson>     lessons     = lessonSampleData.create(today, sampleData.lessons(), groups, rooms, teachers,
                subjects);

        LOGGER.info("Sample data generated: {} groups, {} teachers, {} students, {} lessons",
                groups.size(), teachers.size(), students.size(), lessons.size());

        // One user of every role, so you can log in and try the application as that role.
        List<User> loginUsers = new ArrayList<>(users);
        loginUsers.add(teachers.getFirst().getUser());
        loginUsers.add(students.getFirst().getUser());
        logLoginUsers(loginUsers);

        return true;

    }

    private void logLoginUsers(List<User> loginUsers) {

        LOGGER.info("Sample users to log in with, password \"{}\":", samplePassword);

        for (User user : loginUsers) {
            String roleNames = user.getRoles().stream()
                    .map(Role::getName)
                    .collect(Collectors.joining(", "));
            LOGGER.info("  {} - {}", roleNames, user.getEmail());
        }

    }

    private SampleData readSampleData() {
        try (InputStream inputStream = new ClassPathResource(SAMPLE_DATA_FILE).getInputStream()) {
            return jsonMapper.readValue(inputStream, SampleData.class);
        } catch (IOException exception) {
            throw new UncheckedIOException("Cannot read " + SAMPLE_DATA_FILE, exception);
        }
    }

}
