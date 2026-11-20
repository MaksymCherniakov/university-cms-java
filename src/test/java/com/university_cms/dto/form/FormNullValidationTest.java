package com.university_cms.dto.form;

import com.university_cms.dto.form.schedule.LessonForm;
import com.university_cms.dto.form.schedule.RoomForm;
import com.university_cms.dto.form.schedule.TimeSlotForm;
import com.university_cms.dto.form.university.DepartmentForm;
import com.university_cms.dto.form.university.FacultyForm;
import com.university_cms.dto.form.university.GroupForm;
import com.university_cms.dto.form.university.SubjectForm;
import com.university_cms.dto.form.user.UserDataForm;
import com.university_cms.model.enums.LessonType;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.params.provider.Arguments.arguments;

/**
 * Every required field of every form must be rejected when it is null, and the error must point to that field.
 */
class FormNullValidationTest {

    private static ValidatorFactory validatorFactory;
    private static Validator validator;

    @BeforeAll
    static void createValidator() {
        validatorFactory = Validation.buildDefaultValidatorFactory();
        validator = validatorFactory.getValidator();
    }

    @AfterAll
    static void closeValidator() {
        validatorFactory.close();
    }

    @Test
    void validate_shouldReturnNoViolations_whenAllFieldsAreValid() {
        List<Object> forms = List.of(validFacultyForm(), validDepartmentForm(), validSubjectForm(), validGroupForm(),
                validRoomForm(), validTimeSlotForm(), validLessonForm(), validUserDataForm());

        forms.forEach(form -> assertThat(validator.validate(form)).as(form.getClass().getSimpleName()).isEmpty());
    }

    @ParameterizedTest(name = "{0}.{1} = null is rejected")
    @MethodSource("requiredFields")
    <T> void validate_shouldRejectRequiredField_whenFieldIsNull(String formName, String fieldName, Supplier<T> validForm,
                                               Consumer<T> setFieldToNull) {
        T form = validForm.get();
        setFieldToNull.accept(form);

        Set<ConstraintViolation<T>> violations = validator.validate(form);

        assertThat(violations)
                .extracting(violation -> violation.getPropertyPath().toString())
                .containsExactly(fieldName);
    }

    @Test
    void validate_shouldRejectLessonForm_whenGroupIdsIsEmpty() {
        LessonForm form = validLessonForm();
        form.setGroupIds(Set.of());

        assertThat(validator.validate(form))
                .extracting(violation -> violation.getPropertyPath().toString())
                .containsExactly("groupIds");
    }

    static Stream<Arguments> requiredFields() {
        return Stream.of(
                field("FacultyForm", "name", FormNullValidationTest::validFacultyForm,
                        (FacultyForm form) -> form.setName(null)),
                field("FacultyForm", "shortName", FormNullValidationTest::validFacultyForm,
                        (FacultyForm form) -> form.setShortName(null)),

                field("DepartmentForm", "name", FormNullValidationTest::validDepartmentForm,
                        (DepartmentForm form) -> form.setName(null)),
                field("DepartmentForm", "facultyId", FormNullValidationTest::validDepartmentForm,
                        (DepartmentForm form) -> form.setFacultyId(null)),

                field("SubjectForm", "name", FormNullValidationTest::validSubjectForm,
                        (SubjectForm form) -> form.setName(null)),
                field("SubjectForm", "code", FormNullValidationTest::validSubjectForm,
                        (SubjectForm form) -> form.setCode(null)),
                field("SubjectForm", "departmentId", FormNullValidationTest::validSubjectForm,
                        (SubjectForm form) -> form.setDepartmentId(null)),

                field("GroupForm", "name", FormNullValidationTest::validGroupForm,
                        (GroupForm form) -> form.setName(null)),
                field("GroupForm", "facultyId", FormNullValidationTest::validGroupForm,
                        (GroupForm form) -> form.setFacultyId(null)),

                field("RoomForm", "name", FormNullValidationTest::validRoomForm,
                        (RoomForm form) -> form.setName(null)),
                field("RoomForm", "building", FormNullValidationTest::validRoomForm,
                        (RoomForm form) -> form.setBuilding(null)),
                field("RoomForm", "capacity", FormNullValidationTest::validRoomForm,
                        (RoomForm form) -> form.setCapacity(null)),

                field("TimeSlotForm", "pairNumber", FormNullValidationTest::validTimeSlotForm,
                        (TimeSlotForm form) -> form.setPairNumber(null)),
                field("TimeSlotForm", "startTime", FormNullValidationTest::validTimeSlotForm,
                        (TimeSlotForm form) -> form.setStartTime(null)),
                field("TimeSlotForm", "endTime", FormNullValidationTest::validTimeSlotForm,
                        (TimeSlotForm form) -> form.setEndTime(null)),
                field("TimeSlotForm", "breakMinutes", FormNullValidationTest::validTimeSlotForm,
                        (TimeSlotForm form) -> form.setBreakMinutes(null)),

                field("LessonForm", "subjectId", FormNullValidationTest::validLessonForm,
                        (LessonForm form) -> form.setSubjectId(null)),
                field("LessonForm", "teacherId", FormNullValidationTest::validLessonForm,
                        (LessonForm form) -> form.setTeacherId(null)),
                field("LessonForm", "roomId", FormNullValidationTest::validLessonForm,
                        (LessonForm form) -> form.setRoomId(null)),
                field("LessonForm", "timeSlotId", FormNullValidationTest::validLessonForm,
                        (LessonForm form) -> form.setTimeSlotId(null)),
                field("LessonForm", "date", FormNullValidationTest::validLessonForm,
                        (LessonForm form) -> form.setDate(null)),
                field("LessonForm", "type", FormNullValidationTest::validLessonForm,
                        (LessonForm form) -> form.setType(null)),
                field("LessonForm", "groupIds", FormNullValidationTest::validLessonForm,
                        (LessonForm form) -> form.setGroupIds(null)),

                field("UserDataForm", "firstName", FormNullValidationTest::validUserDataForm,
                        (UserDataForm form) -> form.setFirstName(null)),
                field("UserDataForm", "lastName", FormNullValidationTest::validUserDataForm,
                        (UserDataForm form) -> form.setLastName(null)),
                field("UserDataForm", "email", FormNullValidationTest::validUserDataForm,
                        (UserDataForm form) -> form.setEmail(null)));
    }

    private static <T> Arguments field(String formName, String fieldName, Supplier<T> validForm,
                                       Consumer<T> setFieldToNull) {
        return arguments(formName, fieldName, validForm, setFieldToNull);
    }

    private static FacultyForm validFacultyForm() {
        FacultyForm form = new FacultyForm();
        form.setName("Faculty of Information Technologies");
        form.setShortName("FIT");
        return form;
    }

    private static DepartmentForm validDepartmentForm() {
        DepartmentForm form = new DepartmentForm();
        form.setName("Software Engineering");
        form.setFacultyId(1L);
        return form;
    }

    private static SubjectForm validSubjectForm() {
        SubjectForm form = new SubjectForm();
        form.setName("Databases");
        form.setCode("DB-101");
        form.setDepartmentId(1L);
        return form;
    }

    private static GroupForm validGroupForm() {
        GroupForm form = new GroupForm();
        form.setName("107");
        form.setFacultyId(1L);
        return form;
    }

    private static RoomForm validRoomForm() {
        RoomForm form = new RoomForm();
        form.setName("301");
        form.setBuilding("Main");
        form.setCapacity(40);
        return form;
    }

    private static TimeSlotForm validTimeSlotForm() {
        TimeSlotForm form = new TimeSlotForm();
        form.setPairNumber(1);
        form.setStartTime(LocalTime.of(8, 30));
        form.setEndTime(LocalTime.of(10, 0));
        form.setBreakMinutes(15);
        return form;
    }

    private static LessonForm validLessonForm() {
        LessonForm form = new LessonForm();
        form.setSubjectId(1L);
        form.setTeacherId(1L);
        form.setRoomId(1L);
        form.setTimeSlotId(1L);
        form.setDate(LocalDate.of(2026, 12, 1));
        form.setType(LessonType.LECTURE);
        form.setGroupIds(Set.of(1L));
        return form;
    }

    private static UserDataForm validUserDataForm() {
        UserDataForm form = new UserDataForm();
        form.setFirstName("Ivan");
        form.setLastName("Petrenko");
        form.setEmail("ivan.petrenko@example.com");
        return form;
    }
}
