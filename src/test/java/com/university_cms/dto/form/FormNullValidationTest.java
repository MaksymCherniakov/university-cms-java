package com.university_cms.dto.form;

import com.university_cms.dto.form.schedule.LessonForm;
import com.university_cms.dto.form.schedule.RoomForm;
import com.university_cms.dto.form.schedule.TimeSlotForm;
import com.university_cms.dto.form.university.DepartmentForm;
import com.university_cms.dto.form.university.FacultyForm;
import com.university_cms.dto.form.university.GroupForm;
import com.university_cms.dto.form.university.StudentForm;
import com.university_cms.dto.form.university.SubjectForm;
import com.university_cms.dto.form.university.TeacherForm;
import com.university_cms.dto.form.user.UserDataForm;
import com.university_cms.model.enums.LessonType;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Every required field of every form must be rejected when it is null, and the error must point to that field.
 * A test of a form sets all its required fields to null and expects exactly one error for each of them.
 * <p>
 * The forms below are valid. They are mutable, so they are instance fields: JUnit creates a new instance of the class
 * for every test, and a test that sets a field to null does not change the forms of the other tests.
 */
class FormNullValidationTest {

    /** The names of the fields that several forms have, as the validator reports them. */
    private static final String NAME       = "name";
    private static final String FACULTY_ID = "facultyId";
    private static final String FIRST_NAME = "firstName";
    private static final String LAST_NAME  = "lastName";
    private static final String EMAIL      = "email";

    private static ValidatorFactory validatorFactory;
    private static Validator        validator;

    private final FacultyForm    facultyForm    = facultyForm("Faculty of Information Technologies", "FIT");
    private final DepartmentForm departmentForm = departmentForm("Software Engineering", 1L);
    private final SubjectForm    subjectForm    = subjectForm("Databases", "DB-101", 2L);
    private final GroupForm      groupForm      = groupForm("107", 3L);
    private final RoomForm       roomForm       = roomForm("301", "Main", 40);
    private final TimeSlotForm   timeSlotForm   = timeSlotForm(1, LocalTime.of(8, 30), LocalTime.of(10, 0), 15);
    private final LessonForm     lessonForm     =
            lessonForm(4L, 5L, 6L, 7L, LocalDate.of(2026, 12, 1), LessonType.LECTURE, Set.of(8L));
    private final UserDataForm   userDataForm   = userDataForm("Ivan", "Petrenko", "ivan.petrenko@example.com");

    private final StudentForm    studentForm    = studentForm("Maria", "Melnyk", "maria.melnyk@example.com");
    private final TeacherForm    teacherForm    = teacherForm("Ivan", "Petrenko", "ivan.petrenko@example.com", 9L);

    @BeforeAll
    static void createValidator() {
        validatorFactory = Validation.buildDefaultValidatorFactory();
        validator        = validatorFactory.getValidator();
    }

    @AfterAll
    static void closeValidator() {
        validatorFactory.close();
    }

    @Test
    void validate_shouldReturnNoViolations_whenAllFieldsAreValid() {

        List<Object> forms = List.of(facultyForm, departmentForm, subjectForm, groupForm, roomForm, timeSlotForm,
                lessonForm, userDataForm, studentForm, teacherForm);

        for (Object form : forms) {
            assertThat(validator.validate(form)).as(form.getClass().getSimpleName()).isEmpty();
        }

    }

    @Test
    void validate_shouldRejectEveryRequiredFieldOfFacultyForm_whenFieldsAreNull() {

        facultyForm.setName(null);
        facultyForm.setShortName(null);

        assertThat(invalidFields(facultyForm)).containsExactlyInAnyOrder(NAME, "shortName");

    }

    @Test
    void validate_shouldRejectEveryRequiredFieldOfDepartmentForm_whenFieldsAreNull() {

        departmentForm.setName(null);
        departmentForm.setFacultyId(null);

        assertThat(invalidFields(departmentForm)).containsExactlyInAnyOrder(NAME, FACULTY_ID);

    }

    @Test
    void validate_shouldRejectEveryRequiredFieldOfSubjectForm_whenFieldsAreNull() {

        subjectForm.setName(null);
        subjectForm.setCode(null);
        subjectForm.setDepartmentId(null);

        assertThat(invalidFields(subjectForm)).containsExactlyInAnyOrder(NAME, "code", "departmentId");

    }

    @Test
    void validate_shouldRejectEveryRequiredFieldOfGroupForm_whenFieldsAreNull() {

        groupForm.setName(null);
        groupForm.setFacultyId(null);

        assertThat(invalidFields(groupForm)).containsExactlyInAnyOrder(NAME, FACULTY_ID);

    }

    @Test
    void validate_shouldRejectEveryRequiredFieldOfRoomForm_whenFieldsAreNull() {

        roomForm.setName(null);
        roomForm.setBuilding(null);
        roomForm.setCapacity(null);

        assertThat(invalidFields(roomForm)).containsExactlyInAnyOrder(NAME, "building", "capacity");

    }

    @Test
    void validate_shouldRejectEveryRequiredFieldOfTimeSlotForm_whenFieldsAreNull() {

        timeSlotForm.setPairNumber(null);
        timeSlotForm.setStartTime(null);
        timeSlotForm.setEndTime(null);
        timeSlotForm.setBreakMinutes(null);

        assertThat(invalidFields(timeSlotForm))
                .containsExactlyInAnyOrder("pairNumber", "startTime", "endTime", "breakMinutes");

    }

    @Test
    void validate_shouldRejectEveryRequiredFieldOfLessonForm_whenFieldsAreNull() {

        lessonForm.setSubjectId(null);
        lessonForm.setTeacherId(null);
        lessonForm.setRoomId(null);
        lessonForm.setTimeSlotId(null);
        lessonForm.setDate(null);
        lessonForm.setType(null);
        lessonForm.setGroupIds(null);

        assertThat(invalidFields(lessonForm)).containsExactlyInAnyOrder(
                "subjectId", "teacherId", "roomId", "timeSlotId", "date", "type", "groupIds");

    }

    @Test
    void validate_shouldRejectGroupIdsOfLessonForm_whenNoGroupIsChosen() {

        lessonForm.setGroupIds(Set.of());

        assertThat(invalidFields(lessonForm)).containsExactly("groupIds");

    }

    @Test
    void validate_shouldRejectEveryRequiredFieldOfUserDataForm_whenFieldsAreNull() {

        userDataForm.setFirstName(null);
        userDataForm.setLastName(null);
        userDataForm.setEmail(null);

        assertThat(invalidFields(userDataForm)).containsExactlyInAnyOrder(FIRST_NAME, LAST_NAME, EMAIL);

    }

    @Test
    void validate_shouldRejectEveryRequiredFieldOfStudentForm_whenFieldsAreNull() {

        studentForm.setFirstName(null);
        studentForm.setLastName(null);
        studentForm.setEmail(null);

        assertThat(invalidFields(studentForm)).containsExactlyInAnyOrder(FIRST_NAME, LAST_NAME, EMAIL);

    }

    @Test
    void validate_shouldRejectEveryRequiredFieldOfTeacherForm_whenFieldsAreNull() {

        teacherForm.setFirstName(null);
        teacherForm.setLastName(null);
        teacherForm.setEmail(null);
        teacherForm.setDepartmentId(null);

        assertThat(invalidFields(teacherForm))
                .containsExactlyInAnyOrder(FIRST_NAME, LAST_NAME, EMAIL, "departmentId");

    }

    private static List<String> invalidFields(Object form) {

        Set<ConstraintViolation<Object>> violations = validator.validate(form);

        return violations.stream()
                .map(violation -> violation.getPropertyPath().toString())
                .toList();

    }

    private static FacultyForm facultyForm(String name, String shortName) {
        FacultyForm form = new FacultyForm();
        form.setName(name);
        form.setShortName(shortName);
        return form;
    }

    private static DepartmentForm departmentForm(String name, Long facultyId) {
        DepartmentForm form = new DepartmentForm();
        form.setName(name);
        form.setFacultyId(facultyId);
        return form;
    }

    private static SubjectForm subjectForm(String name, String code, Long departmentId) {
        SubjectForm form = new SubjectForm();
        form.setName(name);
        form.setCode(code);
        form.setDepartmentId(departmentId);
        return form;
    }

    private static GroupForm groupForm(String name, Long facultyId) {
        GroupForm form = new GroupForm();
        form.setName(name);
        form.setFacultyId(facultyId);
        return form;
    }

    private static RoomForm roomForm(String name, String building, Integer capacity) {
        RoomForm form = new RoomForm();
        form.setName(name);
        form.setBuilding(building);
        form.setCapacity(capacity);
        return form;
    }

    private static TimeSlotForm timeSlotForm(Integer pairNumber, LocalTime startTime, LocalTime endTime,
                                             Integer breakMinutes) {
        TimeSlotForm form = new TimeSlotForm();
        form.setPairNumber(pairNumber);
        form.setStartTime(startTime);
        form.setEndTime(endTime);
        form.setBreakMinutes(breakMinutes);
        return form;
    }

    private static LessonForm lessonForm(Long subjectId, Long teacherId, Long roomId, Long timeSlotId, LocalDate date,
                                         LessonType type, Set<Long> groupIds) {
        LessonForm form = new LessonForm();
        form.setSubjectId(subjectId);
        form.setTeacherId(teacherId);
        form.setRoomId(roomId);
        form.setTimeSlotId(timeSlotId);
        form.setDate(date);
        form.setType(type);
        form.setGroupIds(groupIds);
        return form;
    }

    private static UserDataForm userDataForm(String firstName, String lastName, String email) {
        UserDataForm form = new UserDataForm();
        form.setFirstName(firstName);
        form.setLastName(lastName);
        form.setEmail(email);
        return form;
    }

    private static StudentForm studentForm(String firstName, String lastName, String email) {
        StudentForm form = new StudentForm();
        form.setFirstName(firstName);
        form.setLastName(lastName);
        form.setEmail(email);
        return form;
    }

    private static TeacherForm teacherForm(String firstName, String lastName, String email, Long departmentId) {
        TeacherForm form = new TeacherForm();
        form.setFirstName(firstName);
        form.setLastName(lastName);
        form.setEmail(email);
        form.setDepartmentId(departmentId);
        return form;
    }

}
