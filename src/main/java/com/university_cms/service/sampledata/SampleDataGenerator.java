package com.university_cms.service.sampledata;

import com.university_cms.model.Department;
import com.university_cms.model.Faculty;
import com.university_cms.model.Group;
import com.university_cms.model.Lesson;
import com.university_cms.model.Room;
import com.university_cms.model.Student;
import com.university_cms.model.Subject;
import com.university_cms.model.Teacher;
import com.university_cms.repository.FacultyRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

/**
 * Fills an empty database with sample data for development. Every kind of record is created by its own
 * *SampleData class; this class only decides whether to generate and calls them in the order of their links
 * (a department needs its faculty, a student needs a group, a lesson needs almost everything).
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

    private final FacultyRepository    facultyRepository;
    private final FacultySampleData    facultySampleData;
    private final DepartmentSampleData departmentSampleData;
    private final SubjectSampleData    subjectSampleData;
    private final RoomSampleData       roomSampleData;
    private final GroupSampleData      groupSampleData;
    private final TeacherSampleData    teacherSampleData;
    private final StudentSampleData    studentSampleData;
    private final LessonSampleData     lessonSampleData;

    public SampleDataGenerator(FacultyRepository facultyRepository, FacultySampleData facultySampleData,
                               DepartmentSampleData departmentSampleData, SubjectSampleData subjectSampleData,
                               RoomSampleData roomSampleData, GroupSampleData groupSampleData,
                               TeacherSampleData teacherSampleData, StudentSampleData studentSampleData,
                               LessonSampleData lessonSampleData) {

        this.facultyRepository    = facultyRepository;
        this.facultySampleData    = facultySampleData;
        this.departmentSampleData = departmentSampleData;
        this.subjectSampleData    = subjectSampleData;
        this.roomSampleData       = roomSampleData;
        this.groupSampleData      = groupSampleData;
        this.teacherSampleData    = teacherSampleData;
        this.studentSampleData    = studentSampleData;
        this.lessonSampleData     = lessonSampleData;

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

        List<Faculty>    faculties   = facultySampleData.create();
        List<Department> departments = departmentSampleData.create(faculties);
        List<Subject>    subjects    = subjectSampleData.create(departments);
        List<Room>       rooms       = roomSampleData.create();
        List<Group>      groups      = groupSampleData.create(faculties);
        List<Teacher>    teachers    = teacherSampleData.create(departments);
        List<Student>    students    = studentSampleData.create(groups);
        List<Lesson>     lessons     = lessonSampleData.create(today, groups, rooms, teachers, subjects);

        LOGGER.info("Sample data generated: {} groups, {} teachers, {} students, {} lessons",
                groups.size(), teachers.size(), students.size(), lessons.size());

        return true;

    }

}
