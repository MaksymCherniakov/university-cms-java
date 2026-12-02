package com.university_cms.controller.schedule;

import com.university_cms.config.SecurityConfig;
import com.university_cms.controller.enums.message.LessonMessage;
import com.university_cms.dto.form.schedule.LessonForm;
import com.university_cms.dto.row.schedule.LessonManageRow;
import com.university_cms.dto.row.schedule.LessonRow;
import com.university_cms.dto.view.schedule.LessonConflict;
import com.university_cms.dto.view.schedule.LessonConflictKind;
import com.university_cms.exception.schedule.LessonCancelledException;
import com.university_cms.exception.schedule.LessonConflictException;
import com.university_cms.exception.schedule.LessonDateInPastException;
import com.university_cms.exception.schedule.LessonInPastException;
import com.university_cms.exception.schedule.TeacherInactiveException;
import com.university_cms.model.enums.LessonType;
import com.university_cms.service.schedule.LessonService;
import com.university_cms.service.schedule.RoomService;
import com.university_cms.service.schedule.ScheduleView;
import com.university_cms.service.schedule.TimeSlotService;
import com.university_cms.service.university.GroupService;
import com.university_cms.service.university.SubjectService;
import com.university_cms.service.university.TeacherService;
import com.university_cms.service.time.CurrentDate;
import com.university_cms.service.user.CurrentUser;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import static com.university_cms.security.TestCurrentUsers.currentUser;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.matchesPattern;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@WebMvcTest(LessonController.class)
@Import({SecurityConfig.class, CurrentDate.class})
class LessonControllerTest {

    private static final CurrentUser STAFF_USER = currentUser("staff@university.example", "STAFF");

    private static final String LESSONS_URL = "/lessons";
    private static final String LOGIN_URL   = "/login";

    private static final Long LESSON_ID = 5L;

    private static final LocalDate LESSON_DATE = LocalDate.of(2026, 12, 15);
    private static final LocalDate OTHER_DATE  = LocalDate.of(2026, 12, 20);

    private static final Long SUBJECT_ID   = 10L;
    private static final Long TEACHER_ID   = 20L;
    private static final Long ROOM_ID      = 30L;
    private static final Long TIME_SLOT_ID = 40L;
    private static final Long FIRST_GROUP_ID  = 1L;
    private static final Long SECOND_GROUP_ID = 2L;

    private static final LessonRow DATABASES_LECTURE = new LessonRow(1L, LESSON_DATE, 1, LocalTime.of(8, 30),
            LocalTime.of(10, 0), "Databases", LessonType.LECTURE, "Ivan", "Petrenko", "Main", "301", false,
            List.of("FIT-107", "FIT-108"));

    private static final LessonRow ALGORITHMS_LAB = new LessonRow(2L, LESSON_DATE, 2, LocalTime.of(10, 15),
            LocalTime.of(11, 45), "Algorithms", LessonType.LAB, "Olha", "Kovalenko", "Main", "201", true,
            List.of("FIT-107"));

    private static final LessonManageRow OPEN_ROW      = new LessonManageRow(DATABASES_LECTURE, true, SUBJECT_ID,
            TEACHER_ID, ROOM_ID, TIME_SLOT_ID, List.of(FIRST_GROUP_ID, SECOND_GROUP_ID));
    private static final LessonManageRow CANCELLED_ROW = new LessonManageRow(ALGORITHMS_LAB, true, SUBJECT_ID,
            TEACHER_ID, ROOM_ID, TIME_SLOT_ID, List.of(FIRST_GROUP_ID));

    private static final LessonConflict BUSY_TEACHER = new LessonConflict(LessonConflictKind.TEACHER,
            "Petrenko Ivan", DATABASES_LECTURE);

    private static final String EMPTY_MESSAGE = "No lessons for this period.";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private LessonService lessonService;

    @MockitoBean
    private SubjectService subjectService;

    @MockitoBean
    private TeacherService teacherService;

    @MockitoBean
    private RoomService roomService;

    @MockitoBean
    private TimeSlotService timeSlotService;

    @MockitoBean
    private GroupService groupService;

    @Test
    void list_shouldShowRestoreInsteadOfEditAndCancelButtons_whenLessonIsCancelled() throws Exception {

        LocalDate today = LocalDate.now();

        when(lessonService.findManageRows(today, ScheduleView.DAY, STAFF_USER))
                .thenReturn(List.of(OPEN_ROW, CANCELLED_ROW));

        mockMvc.perform(get(LESSONS_URL).with(user(STAFF_USER)))
                .andExpect(status().isOk())
                .andExpect(view().name(LessonController.LIST_VIEW))
                .andExpect(model().attribute(LessonController.LESSONS_ATTRIBUTE, List.of(OPEN_ROW, CANCELLED_ROW)))
                .andExpect(model().attribute(LessonController.DATE_ATTRIBUTE, today))
                .andExpect(model().attribute(LessonController.VIEW_ATTRIBUTE, ScheduleView.DAY))
                .andExpect(model().attributeExists(LessonController.FORM_ATTRIBUTE))
                .andExpect(model().attributeDoesNotExist(LessonController.OPEN_MODAL_ATTRIBUTE))
                .andExpect(content().string(containsString(DATABASES_LECTURE.subjectName())))
                .andExpect(content().string(containsString(String.join(", ", DATABASES_LECTURE.groupNames()))))
                .andExpect(content().string(containsString("data-edit-lesson-id=\"" + DATABASES_LECTURE.id() + "\"")))
                .andExpect(content().string(containsString("data-cancel-lesson-id=\"" + DATABASES_LECTURE.id() + "\"")))
                .andExpect(content().string(containsString(ALGORITHMS_LAB.subjectName())))
                .andExpect(content().string(containsString("Cancelled")))
                .andExpect(content().string(not(containsString("data-edit-lesson-id=\"" + ALGORITHMS_LAB.id() + "\""))))
                .andExpect(content().string(not(containsString("data-cancel-lesson-id=\"" + ALGORITHMS_LAB.id() + "\""))))
                .andExpect(content().string(containsString("data-restore-lesson-id=\"" + ALGORITHMS_LAB.id() + "\"")))
                .andExpect(content().string(not(containsString("data-restore-lesson-id=\"" + DATABASES_LECTURE.id() + "\""))))
                .andExpect(content().string(not(containsString(EMPTY_MESSAGE))));

    }

    @Test
    void list_shouldPassChosenDateAndMonthToService_whenParametersAreGiven() throws Exception {

        when(lessonService.findManageRows(LESSON_DATE, ScheduleView.MONTH, STAFF_USER))
                .thenReturn(List.of(OPEN_ROW));

        mockMvc.perform(get(LESSONS_URL).param("date", LESSON_DATE.toString()).param("view", "month")
                        .with(user(STAFF_USER)))
                .andExpect(status().isOk())
                .andExpect(model().attribute(LessonController.DATE_ATTRIBUTE, LESSON_DATE))
                .andExpect(model().attribute(LessonController.VIEW_ATTRIBUTE, ScheduleView.MONTH))
                .andExpect(content().string(containsString("value=\"" + LESSON_DATE + "\"")));

        verify(lessonService).findManageRows(LESSON_DATE, ScheduleView.MONTH, STAFF_USER);

    }

    @Test
    void list_shouldShowEmptyMessage_whenPeriodHasNoLessons() throws Exception {

        mockMvc.perform(get(LESSONS_URL).param("date", LESSON_DATE.toString()).with(user(STAFF_USER)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(EMPTY_MESSAGE)));

    }

    @ParameterizedTest
    @ValueSource(strings = {"ADMIN", "OWNER"})
    void list_shouldBeAvailable_whenUserIsAdminOrOwner(String role) throws Exception {

        mockMvc.perform(get(LESSONS_URL).with(user(currentUser("user@university.example", role))))
                .andExpect(status().isOk());

    }

    @ParameterizedTest
    @ValueSource(strings = {"TEACHER", "STUDENT"})
    void list_shouldReturnForbiddenAndReadNothing_whenUserIsTeacherOrStudent(String role) throws Exception {

        mockMvc.perform(get(LESSONS_URL).with(user(currentUser("user@university.example", role))))
                .andExpect(status().isForbidden());

        verifyNoInteractions(lessonService);

    }

    @Test
    void list_shouldRedirectToLogin_whenUserIsAnonymous() throws Exception {

        mockMvc.perform(get(LESSONS_URL))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl(LOGIN_URL));

    }

    @ParameterizedTest
    @ValueSource(strings = {"date=abc", "view=week"})
    void list_shouldReturnBadRequestAndReadNothing_whenParameterIsWrong(String query) throws Exception {

        mockMvc.perform(get(LESSONS_URL + "?" + query).with(user(STAFF_USER)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(lessonService);

    }

    @Test
    void create_shouldCreateLessonAndRedirectToItsPeriodWithMessage_whenFormIsValid() throws Exception {

        mockMvc.perform(validForm(post(LESSONS_URL)).param("view", "month"))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl(LESSONS_URL + "?date=" + LESSON_DATE + "&view=month"))
                .andExpect(flash().attribute(LessonController.SUCCESS_ATTRIBUTE, LessonMessage.CREATED.getKey()));

        ArgumentCaptor<LessonForm> formCaptor = ArgumentCaptor.forClass(LessonForm.class);
        verify(lessonService).create(formCaptor.capture(), eq(STAFF_USER));

        LessonForm form = formCaptor.getValue();

        assertThat(form.getSubjectId()).isEqualTo(SUBJECT_ID);
        assertThat(form.getTeacherId()).isEqualTo(TEACHER_ID);
        assertThat(form.getRoomId()).isEqualTo(ROOM_ID);
        assertThat(form.getTimeSlotId()).isEqualTo(TIME_SLOT_ID);
        assertThat(form.getDate()).isEqualTo(LESSON_DATE);
        assertThat(form.getType()).isEqualTo(LessonType.LECTURE);
        assertThat(form.getGroupIds()).isEqualTo(Set.of(FIRST_GROUP_ID, SECOND_GROUP_ID));

    }

    @Test
    void create_shouldShowErrorsNearFieldsAndSaveNothing_whenFormIsEmpty() throws Exception {

        mockMvc.perform(post(LESSONS_URL).with(user(STAFF_USER)).with(csrf()))
                .andExpect(status().isOk())
                .andExpect(view().name(LessonController.LIST_VIEW))
                .andExpect(model().attribute(LessonController.OPEN_MODAL_ATTRIBUTE, true))
                .andExpect(model().attributeHasFieldErrors(LessonController.FORM_ATTRIBUTE, "subjectId",
                        "teacherId", "roomId", "timeSlotId", "date", "type", "groupIds"));

        verify(lessonService, never()).create(any(), any());

    }

    @Test
    void create_shouldKeepDateInIsoFormatForDateInput_whenTeacherIsBusy() throws Exception {

        doThrow(new LessonConflictException(List.of(BUSY_TEACHER)))
                .when(lessonService).create(any(LessonForm.class), eq(STAFF_USER));

        mockMvc.perform(validForm(post(LESSONS_URL)).locale(Locale.US))
                .andExpect(content().string(matchesPattern("(?s).*<input[^>]*id=\"date\"[^>]*value=\"" + LESSON_DATE + "\".*")));

    }

    @Test
    void create_shouldShowWindowWithBusyLessonsAndTypedValues_whenTeacherIsBusy() throws Exception {

        doThrow(new LessonConflictException(List.of(BUSY_TEACHER)))
                .when(lessonService).create(any(LessonForm.class), eq(STAFF_USER));

        mockMvc.perform(validForm(post(LESSONS_URL)))
                .andExpect(status().isOk())
                .andExpect(view().name(LessonController.LIST_VIEW))
                .andExpect(model().attribute(LessonController.OPEN_MODAL_ATTRIBUTE, true))
                .andExpect(model().attribute(LessonController.CONFLICTS_ATTRIBUTE, List.of(BUSY_TEACHER)))
                .andExpect(content().string(containsString(BUSY_TEACHER.busyName())))
                .andExpect(content().string(containsString(DATABASES_LECTURE.subjectName())))
                .andExpect(content().string(containsString(LESSON_DATE.toString())));

    }

    @Test
    void create_shouldShowErrorNearDate_whenDateIsPastAndUserIsStaff() throws Exception {

        doThrow(new LessonDateInPastException(LESSON_DATE))
                .when(lessonService).create(any(LessonForm.class), eq(STAFF_USER));

        mockMvc.perform(validForm(post(LESSONS_URL)))
                .andExpect(status().isOk())
                .andExpect(view().name(LessonController.LIST_VIEW))
                .andExpect(model().attribute(LessonController.OPEN_MODAL_ATTRIBUTE, true))
                .andExpect(model().attributeHasFieldErrorCode(LessonController.FORM_ATTRIBUTE, "date",
                        LessonController.DATE_PAST_ERROR_CODE));

    }

    @Test
    void create_shouldShowErrorNearTeacher_whenTeacherIsNotActive() throws Exception {

        doThrow(new TeacherInactiveException(TEACHER_ID))
                .when(lessonService).create(any(LessonForm.class), eq(STAFF_USER));

        mockMvc.perform(validForm(post(LESSONS_URL)))
                .andExpect(status().isOk())
                .andExpect(view().name(LessonController.LIST_VIEW))
                .andExpect(model().attribute(LessonController.OPEN_MODAL_ATTRIBUTE, true))
                .andExpect(model().attributeHasFieldErrorCode(LessonController.FORM_ATTRIBUTE, "teacherId",
                        LessonController.TEACHER_INACTIVE_ERROR_CODE));

    }

    @Test
    void update_shouldShowErrorNearTeacher_whenTeacherIsNotActive() throws Exception {

        doThrow(new TeacherInactiveException(TEACHER_ID))
                .when(lessonService).update(eq(LESSON_ID), any(LessonForm.class), eq(STAFF_USER));

        mockMvc.perform(validForm(post(LESSONS_URL + "/" + LESSON_ID)))
                .andExpect(status().isOk())
                .andExpect(view().name(LessonController.LIST_VIEW))
                .andExpect(model().attribute(LessonController.OPEN_MODAL_ATTRIBUTE, true))
                .andExpect(model().attribute(LessonController.LESSON_ID_ATTRIBUTE, LESSON_ID))
                .andExpect(model().attributeHasFieldErrorCode(LessonController.FORM_ATTRIBUTE, "teacherId",
                        LessonController.TEACHER_INACTIVE_ERROR_CODE));

    }

    @Test
    void update_shouldUpdateLessonAndRedirectToItsPeriodWithMessage_whenFormIsValid() throws Exception {

        mockMvc.perform(validForm(post(LESSONS_URL + "/" + LESSON_ID)))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl(LESSONS_URL + "?date=" + LESSON_DATE + "&view=day"))
                .andExpect(flash().attribute(LessonController.SUCCESS_ATTRIBUTE, LessonMessage.UPDATED.getKey()));

        verify(lessonService).update(eq(LESSON_ID), any(LessonForm.class), eq(STAFF_USER));

    }

    @Test
    void update_shouldShowWindowOfThisLessonWithErrors_whenFormIsEmpty() throws Exception {

        mockMvc.perform(post(LESSONS_URL + "/" + LESSON_ID).with(user(STAFF_USER)).with(csrf()))
                .andExpect(status().isOk())
                .andExpect(view().name(LessonController.LIST_VIEW))
                .andExpect(model().attribute(LessonController.LESSON_ID_ATTRIBUTE, LESSON_ID))
                .andExpect(model().attribute(LessonController.OPEN_MODAL_ATTRIBUTE, true))
                .andExpect(content().string(containsString("action=\"" + LESSONS_URL + "/" + LESSON_ID + "\"")));

    }

    @Test
    void update_shouldShowWindowOfThisLessonWithBusyLessons_whenTeacherIsBusy() throws Exception {

        doThrow(new LessonConflictException(List.of(BUSY_TEACHER)))
                .when(lessonService).update(eq(LESSON_ID), any(LessonForm.class), eq(STAFF_USER));

        mockMvc.perform(validForm(post(LESSONS_URL + "/" + LESSON_ID)))
                .andExpect(status().isOk())
                .andExpect(model().attribute(LessonController.LESSON_ID_ATTRIBUTE, LESSON_ID))
                .andExpect(model().attribute(LessonController.CONFLICTS_ATTRIBUTE, List.of(BUSY_TEACHER)));

    }

    @Test
    void update_shouldRedirectWithErrorMessage_whenLessonIsPastAndUserIsStaff() throws Exception {

        doThrow(new LessonInPastException(LESSON_ID))
                .when(lessonService).update(eq(LESSON_ID), any(LessonForm.class), eq(STAFF_USER));

        mockMvc.perform(validForm(post(LESSONS_URL + "/" + LESSON_ID)))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl(LESSONS_URL + "?date=" + LESSON_DATE + "&view=day"))
                .andExpect(flash().attribute(LessonController.ERROR_ATTRIBUTE, LessonMessage.IS_PAST.getKey()));

    }

    @Test
    void update_shouldRedirectWithErrorMessage_whenLessonIsCancelled() throws Exception {

        doThrow(new LessonCancelledException(LESSON_ID))
                .when(lessonService).update(eq(LESSON_ID), any(LessonForm.class), eq(STAFF_USER));

        mockMvc.perform(validForm(post(LESSONS_URL + "/" + LESSON_ID)))
                .andExpect(status().isFound())
                .andExpect(flash().attribute(LessonController.ERROR_ATTRIBUTE, LessonMessage.IS_CANCELLED.getKey()));

    }

    @Test
    void update_shouldReturnNotFound_whenLessonDoesNotExist() throws Exception {

        doThrow(new EntityNotFoundException("Lesson not found"))
                .when(lessonService).update(eq(LESSON_ID), any(LessonForm.class), eq(STAFF_USER));

        mockMvc.perform(validForm(post(LESSONS_URL + "/" + LESSON_ID)))
                .andExpect(status().isNotFound());

    }

    @Test
    void cancel_shouldCancelLessonAndRedirectToPeriodWithMessage_whenLessonExists() throws Exception {

        mockMvc.perform(post(LESSONS_URL + "/" + LESSON_ID + "/cancel")
                        .param("date", OTHER_DATE.toString()).param("view", "month")
                        .with(user(STAFF_USER)).with(csrf()))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl(LESSONS_URL + "?date=" + OTHER_DATE + "&view=month"))
                .andExpect(flash().attribute(LessonController.SUCCESS_ATTRIBUTE, LessonMessage.CANCELLED.getKey()));

        verify(lessonService).cancel(LESSON_ID, STAFF_USER);

    }

    @Test
    void cancel_shouldRedirectWithErrorMessage_whenLessonIsPastAndUserIsStaff() throws Exception {

        doThrow(new LessonInPastException(LESSON_ID)).when(lessonService).cancel(LESSON_ID, STAFF_USER);

        mockMvc.perform(post(LESSONS_URL + "/" + LESSON_ID + "/cancel")
                        .param("date", OTHER_DATE.toString())
                        .with(user(STAFF_USER)).with(csrf()))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl(LESSONS_URL + "?date=" + OTHER_DATE + "&view=day"))
                .andExpect(flash().attribute(LessonController.ERROR_ATTRIBUTE, LessonMessage.IS_PAST.getKey()));

    }

    @Test
    void restore_shouldRestoreLessonAndRedirectToPeriodWithMessage_whenLessonExists() throws Exception {

        mockMvc.perform(post(LESSONS_URL + "/" + LESSON_ID + "/restore")
                        .param("date", OTHER_DATE.toString()).param("view", "month")
                        .with(user(STAFF_USER)).with(csrf()))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl(LESSONS_URL + "?date=" + OTHER_DATE + "&view=month"))
                .andExpect(flash().attribute(LessonController.SUCCESS_ATTRIBUTE, LessonMessage.RESTORED.getKey()));

        verify(lessonService).restore(LESSON_ID, STAFF_USER);

    }

    @Test
    void restore_shouldRedirectWithErrorMessage_whenLessonIsPastAndUserIsStaff() throws Exception {

        doThrow(new LessonInPastException(LESSON_ID)).when(lessonService).restore(LESSON_ID, STAFF_USER);

        mockMvc.perform(post(LESSONS_URL + "/" + LESSON_ID + "/restore")
                        .param("date", OTHER_DATE.toString())
                        .with(user(STAFF_USER)).with(csrf()))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl(LESSONS_URL + "?date=" + OTHER_DATE + "&view=day"))
                .andExpect(flash().attribute(LessonController.ERROR_ATTRIBUTE, LessonMessage.IS_PAST.getKey()));

    }

    @Test
    void restore_shouldShowBusyLessonsOnListPage_whenPairIsTakenInTheMeantime() throws Exception {

        doThrow(new LessonConflictException(List.of(BUSY_TEACHER))).when(lessonService)
                .restore(LESSON_ID, STAFF_USER);

        mockMvc.perform(post(LESSONS_URL + "/" + LESSON_ID + "/restore")
                        .param("date", OTHER_DATE.toString())
                        .with(user(STAFF_USER)).with(csrf()))
                .andExpect(status().isOk())
                .andExpect(view().name(LessonController.LIST_VIEW))
                .andExpect(model().attribute(LessonController.RESTORE_CONFLICTS_ATTRIBUTE, List.of(BUSY_TEACHER)))
                .andExpect(content().string(containsString(BUSY_TEACHER.busyName())));

    }

    @Test
    void restore_shouldReturnNotFound_whenLessonDoesNotExist() throws Exception {

        doThrow(new EntityNotFoundException("Lesson not found")).when(lessonService).restore(LESSON_ID, STAFF_USER);

        mockMvc.perform(post(LESSONS_URL + "/" + LESSON_ID + "/restore").with(user(STAFF_USER)).with(csrf()))
                .andExpect(status().isNotFound());

    }

    @Test
    void cancel_shouldReturnNotFound_whenLessonDoesNotExist() throws Exception {

        doThrow(new EntityNotFoundException("Lesson not found")).when(lessonService).cancel(LESSON_ID, STAFF_USER);

        mockMvc.perform(post(LESSONS_URL + "/" + LESSON_ID + "/cancel").with(user(STAFF_USER)).with(csrf()))
                .andExpect(status().isNotFound());

    }

    @ParameterizedTest
    @ValueSource(strings = {"TEACHER", "STUDENT"})
    void changes_shouldReturnForbiddenAndChangeNothing_whenUserIsTeacherOrStudent(String role) throws Exception {

        CurrentUser currentUser = currentUser("user@university.example", role);

        mockMvc.perform(validForm(post(LESSONS_URL), currentUser)).andExpect(status().isForbidden());
        mockMvc.perform(validForm(post(LESSONS_URL + "/" + LESSON_ID), currentUser))
                .andExpect(status().isForbidden());
        mockMvc.perform(post(LESSONS_URL + "/" + LESSON_ID + "/cancel").with(user(currentUser)).with(csrf()))
                .andExpect(status().isForbidden());
        mockMvc.perform(post(LESSONS_URL + "/" + LESSON_ID + "/restore").with(user(currentUser)).with(csrf()))
                .andExpect(status().isForbidden());

        verifyNoInteractions(lessonService);

    }

    @Test
    void changes_shouldRedirectToLogin_whenUserIsAnonymous() throws Exception {

        mockMvc.perform(post(LESSONS_URL + "/" + LESSON_ID + "/cancel").with(csrf()))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl(LOGIN_URL));

        verifyNoInteractions(lessonService);

    }

    private static MockHttpServletRequestBuilder validForm(MockHttpServletRequestBuilder request) {
        return validForm(request, STAFF_USER);
    }

    private static MockHttpServletRequestBuilder validForm(MockHttpServletRequestBuilder request,
                                                           CurrentUser currentUser) {

        return request
                .param("subjectId", SUBJECT_ID.toString())
                .param("teacherId", TEACHER_ID.toString())
                .param("roomId", ROOM_ID.toString())
                .param("timeSlotId", TIME_SLOT_ID.toString())
                .param("date", LESSON_DATE.toString())
                .param("type", LessonType.LECTURE.name())
                .param("groupIds", FIRST_GROUP_ID.toString(), SECOND_GROUP_ID.toString())
                .with(user(currentUser))
                .with(csrf());

    }

}
