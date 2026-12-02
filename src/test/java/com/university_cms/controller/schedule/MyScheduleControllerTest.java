package com.university_cms.controller.schedule;

import com.university_cms.config.SecurityConfig;
import com.university_cms.dto.row.schedule.LessonRow;
import com.university_cms.dto.view.schedule.ScheduleDay;
import com.university_cms.model.enums.LessonType;
import com.university_cms.security.TestCurrentUsers;
import com.university_cms.controller.enums.message.LessonMessage;
import com.university_cms.dto.view.schedule.LessonConflict;
import com.university_cms.dto.view.schedule.LessonConflictKind;
import com.university_cms.exception.schedule.LessonConflictException;
import com.university_cms.exception.schedule.LessonInPastException;
import com.university_cms.exception.schedule.LessonNotOwnedException;
import com.university_cms.service.schedule.LessonService;
import com.university_cms.service.schedule.ScheduleService;
import com.university_cms.service.schedule.ScheduleView;
import com.university_cms.service.time.CurrentDate;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;

import static com.university_cms.security.TestCurrentUsers.currentUser;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.matchesPattern;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@WebMvcTest(MyScheduleController.class)
@Import({SecurityConfig.class, CurrentDate.class})
class MyScheduleControllerTest {

    private static final String USERNAME         = "user@university.example";
    private static final String STUDENT          = "STUDENT";
    private static final String TEACHER          = "TEACHER";
    private static final String MY_SCHEDULE_URL  = "/my-schedule";
    private static final String LOGIN_URL        = "/login";

    private static final String EMPTY_MESSAGE      = "No lessons for this period.";
    private static final String NO_GROUP_MESSAGE   = "You are not in a group yet.";
    private static final String NO_PROFILE_MESSAGE = "Your account is not linked to a teacher profile.";
    private static final String CANCELLED_MARK     = "Cancelled";
    private static final String TEACHER_HEADER     = "<th scope=\"col\">Teacher</th>";

    private static final DateTimeFormatter DAY_FORMAT = DateTimeFormatter.ofPattern("dd.MM.yyyy");

    private static final LessonRow DATABASES_LECTURE = new LessonRow(1L, LocalDate.of(2026, 12, 7), 1,
            LocalTime.of(8, 30), LocalTime.of(10, 0), "Databases", LessonType.LECTURE, "Ivan", "Petrenko",
            "Main", "301", false, List.of("FIT-107", "FIT-108"));

    private static final LessonRow ALGORITHMS_LAB = new LessonRow(2L, LocalDate.of(2026, 12, 11), 2,
            LocalTime.of(10, 15), LocalTime.of(11, 45), "Algorithms", LessonType.LAB, "Olha", "Kovalenko",
            "Main", "201", true, List.of("FIT-107"));

    private static final List<ScheduleDay> DAYS = List.of(
            new ScheduleDay(DATABASES_LECTURE.date(), List.of(DATABASES_LECTURE)),
            new ScheduleDay(ALGORITHMS_LAB.date(), List.of(ALGORITHMS_LAB)));

    private static final LocalDate CHOSEN_DATE = LocalDate.of(2026, 12, 15);

    private static final Long LESSON_ID = 5L;

    private static final LocalDate TOMORROW  = LocalDate.now().plusDays(1);
    private static final LocalDate YESTERDAY = LocalDate.now().minusDays(1);

    private static final LessonRow FUTURE_LESSON = new LessonRow(11L, TOMORROW, 1, LocalTime.of(8, 30),
            LocalTime.of(10, 0), "Physics", LessonType.LECTURE, "Ivan", "Petrenko", "Main", "301", false,
            List.of("FIT-107"));

    private static final LessonRow FUTURE_CANCELLED_LESSON = new LessonRow(12L, TOMORROW, 2, LocalTime.of(10, 15),
            LocalTime.of(11, 45), "Chemistry", LessonType.LAB, "Ivan", "Petrenko", "Main", "201", true,
            List.of("FIT-107"));

    private static final LessonRow PAST_LESSON = new LessonRow(13L, YESTERDAY, 1, LocalTime.of(8, 30),
            LocalTime.of(10, 0), "Biology", LessonType.PRACTICE, "Ivan", "Petrenko", "Main", "301", false,
            List.of("FIT-107"));

    private static final LessonConflict BUSY_ROOM = new LessonConflict(LessonConflictKind.ROOM, "Main, 301",
            FUTURE_LESSON);

    private static final String CANCEL_ATTRIBUTE  = "data-cancel-lesson-id=\"";
    private static final String RESTORE_ATTRIBUTE = "data-restore-lesson-id=\"";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ScheduleService scheduleService;

    @MockitoBean
    private LessonService lessonService;

    @Test
    void mySchedule_shouldShowLessonsOfGroupGroupedByDays_whenUserIsStudent() throws Exception {

        when(scheduleService.findStudentSchedule(TestCurrentUsers.ID, CHOSEN_DATE, ScheduleView.DAY))
                .thenReturn(Optional.of(DAYS));

        mockMvc.perform(get(MY_SCHEDULE_URL).param("date", CHOSEN_DATE.toString()).with(loggedIn(STUDENT)))
                .andExpect(status().isOk())
                .andExpect(view().name(MyScheduleController.MY_SCHEDULE_VIEW))
                .andExpect(model().attribute(MyScheduleController.DAYS_ATTRIBUTE, DAYS))
                .andExpect(model().attribute(MyScheduleController.TEACHER_ATTRIBUTE, false))
                .andExpect(model().attributeDoesNotExist(MyScheduleController.NO_GROUP_ATTRIBUTE,
                        MyScheduleController.NO_PROFILE_ATTRIBUTE))
                .andExpect(content().string(containsString(DAY_FORMAT.format(DATABASES_LECTURE.date()))))
                .andExpect(content().string(containsString(DAY_FORMAT.format(ALGORITHMS_LAB.date()))))
                .andExpect(content().string(containsString(DATABASES_LECTURE.subjectName())))
                .andExpect(content().string(containsString(DATABASES_LECTURE.startTime().toString())))
                .andExpect(content().string(containsString(String.join(", ", DATABASES_LECTURE.groupNames()))))
                .andExpect(content().string(not(containsString(EMPTY_MESSAGE))));

        verify(scheduleService).findStudentSchedule(TestCurrentUsers.ID, CHOSEN_DATE, ScheduleView.DAY);

    }

    @Test
    void mySchedule_shouldShowTeacherColumn_whenUserIsStudent() throws Exception {

        when(scheduleService.findStudentSchedule(TestCurrentUsers.ID, CHOSEN_DATE, ScheduleView.DAY))
                .thenReturn(Optional.of(DAYS));

        mockMvc.perform(get(MY_SCHEDULE_URL).param("date", CHOSEN_DATE.toString()).with(loggedIn(STUDENT)))
                .andExpect(content().string(containsString(TEACHER_HEADER)))
                .andExpect(content().string(containsString(
                        DATABASES_LECTURE.teacherLastName() + " " + DATABASES_LECTURE.teacherFirstName())));

    }

    @Test
    void mySchedule_shouldMarkCancelledLessonAndNotHideIt_whenLessonIsCancelled() throws Exception {

        when(scheduleService.findStudentSchedule(TestCurrentUsers.ID, CHOSEN_DATE, ScheduleView.DAY))
                .thenReturn(Optional.of(List.of(new ScheduleDay(ALGORITHMS_LAB.date(), List.of(ALGORITHMS_LAB)))));

        mockMvc.perform(get(MY_SCHEDULE_URL).param("date", CHOSEN_DATE.toString()).with(loggedIn(STUDENT)))
                .andExpect(content().string(containsString(ALGORITHMS_LAB.subjectName())))
                .andExpect(content().string(containsString(CANCELLED_MARK)));

    }

    @Test
    void mySchedule_shouldNotShowCancelledMark_whenLessonIsNotCancelled() throws Exception {

        when(scheduleService.findStudentSchedule(TestCurrentUsers.ID, CHOSEN_DATE, ScheduleView.DAY))
                .thenReturn(Optional.of(List.of(new ScheduleDay(DATABASES_LECTURE.date(),
                        List.of(DATABASES_LECTURE)))));

        mockMvc.perform(get(MY_SCHEDULE_URL).param("date", CHOSEN_DATE.toString()).with(loggedIn(STUDENT)))
                .andExpect(content().string(not(containsString(CANCELLED_MARK))));

    }

    @Test
    void mySchedule_shouldUseTodayAndDay_whenNoParametersAreGiven() throws Exception {

        LocalDate today = LocalDate.now();

        when(scheduleService.findStudentSchedule(TestCurrentUsers.ID, today, ScheduleView.DAY))
                .thenReturn(Optional.of(List.of()));

        mockMvc.perform(get(MY_SCHEDULE_URL).with(loggedIn(STUDENT)))
                .andExpect(status().isOk())
                .andExpect(model().attribute(MyScheduleController.DATE_ATTRIBUTE, today))
                .andExpect(model().attribute(MyScheduleController.VIEW_ATTRIBUTE, ScheduleView.DAY))
                .andExpect(content().string(containsString("value=\"" + today + "\"")));

        verify(scheduleService).findStudentSchedule(TestCurrentUsers.ID, today, ScheduleView.DAY);

    }

    @Test
    void mySchedule_shouldPassChosenDateAndMonthToService_whenParametersAreGiven() throws Exception {

        when(scheduleService.findStudentSchedule(TestCurrentUsers.ID, CHOSEN_DATE, ScheduleView.MONTH))
                .thenReturn(Optional.of(DAYS));

        mockMvc.perform(get(MY_SCHEDULE_URL)
                        .param("date", CHOSEN_DATE.toString())
                        .param("view", "month")
                        .with(loggedIn(STUDENT)))
                .andExpect(status().isOk())
                .andExpect(model().attribute(MyScheduleController.DATE_ATTRIBUTE, CHOSEN_DATE))
                .andExpect(model().attribute(MyScheduleController.VIEW_ATTRIBUTE, ScheduleView.MONTH))
                .andExpect(content().string(containsString("value=\"" + CHOSEN_DATE + "\"")))
                .andExpect(content().string(matchesPattern("(?s).*value=\"month\"\\s+selected=\"selected\".*")))
                .andExpect(content().string(not(matchesPattern("(?s).*value=\"day\"\\s+selected=\"selected\".*"))));

        verify(scheduleService).findStudentSchedule(TestCurrentUsers.ID, CHOSEN_DATE, ScheduleView.MONTH);

    }

    @Test
    void mySchedule_shouldShowEmptyMessage_whenPeriodHasNoLessons() throws Exception {

        when(scheduleService.findStudentSchedule(TestCurrentUsers.ID, CHOSEN_DATE, ScheduleView.DAY))
                .thenReturn(Optional.of(List.of()));

        mockMvc.perform(get(MY_SCHEDULE_URL).param("date", CHOSEN_DATE.toString()).with(loggedIn(STUDENT)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(EMPTY_MESSAGE)))
                .andExpect(content().string(not(containsString(NO_GROUP_MESSAGE))));

    }

    @Test
    void mySchedule_shouldShowMessageAboutDeanOfficeAndNoFilter_whenStudentHasNoGroup() throws Exception {

        when(scheduleService.findStudentSchedule(TestCurrentUsers.ID, CHOSEN_DATE, ScheduleView.DAY))
                .thenReturn(Optional.empty());

        mockMvc.perform(get(MY_SCHEDULE_URL).param("date", CHOSEN_DATE.toString()).with(loggedIn(STUDENT)))
                .andExpect(status().isOk())
                .andExpect(model().attribute(MyScheduleController.NO_GROUP_ATTRIBUTE, true))
                .andExpect(model().attributeDoesNotExist(MyScheduleController.DAYS_ATTRIBUTE,
                        MyScheduleController.NO_PROFILE_ATTRIBUTE))
                .andExpect(content().string(containsString(NO_GROUP_MESSAGE)))
                .andExpect(content().string(not(containsString(EMPTY_MESSAGE))))
                .andExpect(content().string(not(containsString("name=\"view\""))));

    }

    @Test
    void mySchedule_shouldShowLessonsOfTeacherWithGroupsAndWithoutTeacherColumn_whenUserIsTeacher()
            throws Exception {

        when(scheduleService.findTeacherSchedule(TestCurrentUsers.ID, CHOSEN_DATE, ScheduleView.DAY))
                .thenReturn(Optional.of(DAYS));

        mockMvc.perform(get(MY_SCHEDULE_URL).param("date", CHOSEN_DATE.toString()).with(loggedIn(TEACHER)))
                .andExpect(status().isOk())
                .andExpect(view().name(MyScheduleController.MY_SCHEDULE_VIEW))
                .andExpect(model().attribute(MyScheduleController.DAYS_ATTRIBUTE, DAYS))
                .andExpect(model().attribute(MyScheduleController.TEACHER_ATTRIBUTE, true))
                .andExpect(content().string(containsString(DATABASES_LECTURE.subjectName())))
                .andExpect(content().string(containsString(String.join(", ", DATABASES_LECTURE.groupNames()))))
                .andExpect(content().string(containsString(DATABASES_LECTURE.roomName())))
                .andExpect(content().string(not(containsString(TEACHER_HEADER))))
                .andExpect(content().string(not(containsString(DATABASES_LECTURE.teacherLastName()))));

        verify(scheduleService).findTeacherSchedule(TestCurrentUsers.ID, CHOSEN_DATE, ScheduleView.DAY);

    }

    @Test
    void mySchedule_shouldShowMessageAboutDeanOffice_whenAccountHasNoTeacherProfile() throws Exception {

        when(scheduleService.findTeacherSchedule(TestCurrentUsers.ID, CHOSEN_DATE, ScheduleView.DAY))
                .thenReturn(Optional.empty());

        mockMvc.perform(get(MY_SCHEDULE_URL).param("date", CHOSEN_DATE.toString()).with(loggedIn(TEACHER)))
                .andExpect(status().isOk())
                .andExpect(model().attribute(MyScheduleController.NO_PROFILE_ATTRIBUTE, true))
                .andExpect(model().attributeDoesNotExist(MyScheduleController.DAYS_ATTRIBUTE,
                        MyScheduleController.NO_GROUP_ATTRIBUTE))
                .andExpect(content().string(containsString(NO_PROFILE_MESSAGE)))
                .andExpect(content().string(not(containsString(NO_GROUP_MESSAGE))));

    }

    @Test
    void mySchedule_shouldShowScheduleOfTeacher_whenUserIsTeacherAndStudent() throws Exception {

        when(scheduleService.findTeacherSchedule(TestCurrentUsers.ID, CHOSEN_DATE, ScheduleView.DAY))
                .thenReturn(Optional.of(DAYS));

        mockMvc.perform(get(MY_SCHEDULE_URL).param("date", CHOSEN_DATE.toString()).with(loggedIn(TEACHER, STUDENT)))
                .andExpect(status().isOk())
                .andExpect(model().attribute(MyScheduleController.TEACHER_ATTRIBUTE, true));

        verify(scheduleService, never()).findStudentSchedule(any(), any(), any());

    }

    @ParameterizedTest
    @ValueSource(strings = {"date=abc", "date=2026-13-01", "view=week"})
    void mySchedule_shouldReturnBadRequestAndReadNothing_whenParameterIsWrong(String query) throws Exception {

        mockMvc.perform(get(MY_SCHEDULE_URL + "?" + query).with(loggedIn(STUDENT)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(scheduleService);

    }

    @ParameterizedTest
    @ValueSource(strings = {"OWNER", "ADMIN", "STAFF"})
    void mySchedule_shouldReturnForbiddenAndReadNothing_whenUserIsNotStudentAndNotTeacher(String role)
            throws Exception {

        mockMvc.perform(get(MY_SCHEDULE_URL).with(loggedIn(role)))
                .andExpect(status().isForbidden());

        verifyNoInteractions(scheduleService);

    }

    @Test
    void mySchedule_shouldRedirectToLoginAndReadNothing_whenUserIsAnonymous() throws Exception {

        mockMvc.perform(get(MY_SCHEDULE_URL))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl(LOGIN_URL));

        verifyNoInteractions(scheduleService);

    }

    @ParameterizedTest
    @ValueSource(strings = {STUDENT, TEACHER})
    void mySchedule_shouldShowMenuItemMySchedule_whenUserIsStudentOrTeacher(String role) throws Exception {

        when(scheduleService.findStudentSchedule(any(), any(), any())).thenReturn(Optional.of(List.of()));
        when(scheduleService.findTeacherSchedule(any(), any(), any())).thenReturn(Optional.of(List.of()));

        mockMvc.perform(get(MY_SCHEDULE_URL).with(loggedIn(role)))
                .andExpect(content().string(containsString("href=\"" + MY_SCHEDULE_URL + "\"")));

    }

    @Test
    void mySchedule_shouldShowCancelAndRestoreButtonsOfFutureLessons_whenUserIsTeacher() throws Exception {

        when(scheduleService.findTeacherSchedule(TestCurrentUsers.ID, CHOSEN_DATE, ScheduleView.DAY))
                .thenReturn(Optional.of(List.of(
                        new ScheduleDay(TOMORROW, List.of(FUTURE_LESSON, FUTURE_CANCELLED_LESSON)))));

        mockMvc.perform(get(MY_SCHEDULE_URL).param("date", CHOSEN_DATE.toString()).with(loggedIn(TEACHER)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(CANCEL_ATTRIBUTE + FUTURE_LESSON.id() + "\"")))
                .andExpect(content().string(not(containsString(CANCEL_ATTRIBUTE + FUTURE_CANCELLED_LESSON.id()))))
                .andExpect(content().string(containsString(RESTORE_ATTRIBUTE + FUTURE_CANCELLED_LESSON.id() + "\"")))
                .andExpect(content().string(not(containsString(RESTORE_ATTRIBUTE + FUTURE_LESSON.id()))));

    }

    @Test
    void mySchedule_shouldShowNoButtons_whenLessonIsPast() throws Exception {

        when(scheduleService.findTeacherSchedule(TestCurrentUsers.ID, CHOSEN_DATE, ScheduleView.DAY))
                .thenReturn(Optional.of(List.of(new ScheduleDay(YESTERDAY, List.of(PAST_LESSON)))));

        mockMvc.perform(get(MY_SCHEDULE_URL).param("date", CHOSEN_DATE.toString()).with(loggedIn(TEACHER)))
                .andExpect(content().string(containsString(PAST_LESSON.subjectName())))
                .andExpect(content().string(not(containsString(CANCEL_ATTRIBUTE + PAST_LESSON.id()))))
                .andExpect(content().string(not(containsString(RESTORE_ATTRIBUTE + PAST_LESSON.id()))));

    }

    @Test
    void mySchedule_shouldShowNoButtons_whenUserIsStudent() throws Exception {

        when(scheduleService.findStudentSchedule(TestCurrentUsers.ID, CHOSEN_DATE, ScheduleView.DAY))
                .thenReturn(Optional.of(List.of(
                        new ScheduleDay(TOMORROW, List.of(FUTURE_LESSON, FUTURE_CANCELLED_LESSON)))));

        mockMvc.perform(get(MY_SCHEDULE_URL).param("date", CHOSEN_DATE.toString()).with(loggedIn(STUDENT)))
                .andExpect(content().string(containsString(FUTURE_LESSON.subjectName())))
                .andExpect(content().string(not(containsString("data-cancel-lesson-id"))))
                .andExpect(content().string(not(containsString("data-restore-lesson-id"))));

    }

    @Test
    void cancel_shouldCancelOwnLessonAndRedirectToPeriodWithMessage_whenUserIsTeacher() throws Exception {

        mockMvc.perform(post(MY_SCHEDULE_URL + "/lessons/" + LESSON_ID + "/cancel")
                        .param("date", CHOSEN_DATE.toString()).param("view", "month")
                        .with(loggedIn(TEACHER)).with(csrf()))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl(MY_SCHEDULE_URL + "?date=" + CHOSEN_DATE + "&view=month"))
                .andExpect(flash().attribute(MyScheduleController.SUCCESS_ATTRIBUTE,
                        LessonMessage.CANCELLED.getKey()));

        verify(lessonService).cancelOwn(LESSON_ID, currentUser(USERNAME, TEACHER));

    }

    @Test
    void cancel_shouldRedirectWithErrorMessage_whenLessonBelongsToAnotherTeacher() throws Exception {

        doThrow(new LessonNotOwnedException(LESSON_ID)).when(lessonService).cancelOwn(any(), any());

        mockMvc.perform(post(MY_SCHEDULE_URL + "/lessons/" + LESSON_ID + "/cancel")
                        .param("date", CHOSEN_DATE.toString())
                        .with(loggedIn(TEACHER)).with(csrf()))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl(MY_SCHEDULE_URL + "?date=" + CHOSEN_DATE + "&view=day"))
                .andExpect(flash().attribute(MyScheduleController.ERROR_ATTRIBUTE, LessonMessage.NOT_OWN.getKey()));

    }

    @Test
    void cancel_shouldRedirectWithErrorMessage_whenLessonIsPast() throws Exception {

        doThrow(new LessonInPastException(LESSON_ID)).when(lessonService).cancelOwn(any(), any());

        mockMvc.perform(post(MY_SCHEDULE_URL + "/lessons/" + LESSON_ID + "/cancel")
                        .param("date", CHOSEN_DATE.toString())
                        .with(loggedIn(TEACHER)).with(csrf()))
                .andExpect(status().isFound())
                .andExpect(flash().attribute(MyScheduleController.ERROR_ATTRIBUTE, LessonMessage.IS_PAST.getKey()));

    }

    @Test
    void restore_shouldRestoreOwnLessonAndRedirectToPeriodWithMessage_whenUserIsTeacher() throws Exception {

        mockMvc.perform(post(MY_SCHEDULE_URL + "/lessons/" + LESSON_ID + "/restore")
                        .param("date", CHOSEN_DATE.toString()).param("view", "month")
                        .with(loggedIn(TEACHER)).with(csrf()))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl(MY_SCHEDULE_URL + "?date=" + CHOSEN_DATE + "&view=month"))
                .andExpect(flash().attribute(MyScheduleController.SUCCESS_ATTRIBUTE,
                        LessonMessage.RESTORED.getKey()));

        verify(lessonService).restoreOwn(LESSON_ID, currentUser(USERNAME, TEACHER));

    }

    @Test
    void restore_shouldRedirectWithErrorMessage_whenLessonBelongsToAnotherTeacher() throws Exception {

        doThrow(new LessonNotOwnedException(LESSON_ID)).when(lessonService).restoreOwn(any(), any());

        mockMvc.perform(post(MY_SCHEDULE_URL + "/lessons/" + LESSON_ID + "/restore")
                        .param("date", CHOSEN_DATE.toString())
                        .with(loggedIn(TEACHER)).with(csrf()))
                .andExpect(status().isFound())
                .andExpect(flash().attribute(MyScheduleController.ERROR_ATTRIBUTE, LessonMessage.NOT_OWN.getKey()));

    }

    @Test
    void restore_shouldShowBusyLessonsOnSchedulePage_whenPairIsTakenInTheMeantime() throws Exception {

        doThrow(new LessonConflictException(List.of(BUSY_ROOM))).when(lessonService).restoreOwn(any(), any());
        when(scheduleService.findTeacherSchedule(TestCurrentUsers.ID, CHOSEN_DATE, ScheduleView.DAY))
                .thenReturn(Optional.of(List.of(new ScheduleDay(TOMORROW, List.of(FUTURE_CANCELLED_LESSON)))));

        mockMvc.perform(post(MY_SCHEDULE_URL + "/lessons/" + LESSON_ID + "/restore")
                        .param("date", CHOSEN_DATE.toString())
                        .with(loggedIn(TEACHER)).with(csrf()))
                .andExpect(status().isOk())
                .andExpect(view().name(MyScheduleController.MY_SCHEDULE_VIEW))
                .andExpect(model().attribute(MyScheduleController.RESTORE_CONFLICTS_ATTRIBUTE, List.of(BUSY_ROOM)))
                .andExpect(content().string(containsString(BUSY_ROOM.busyName())));

    }

    @Test
    void restore_shouldReturnNotFound_whenLessonDoesNotExist() throws Exception {

        doThrow(new EntityNotFoundException("Lesson not found")).when(lessonService).restoreOwn(any(), any());

        mockMvc.perform(post(MY_SCHEDULE_URL + "/lessons/" + LESSON_ID + "/restore")
                        .with(loggedIn(TEACHER)).with(csrf()))
                .andExpect(status().isNotFound());

    }

    @Test
    void changes_shouldRedirectToLogin_whenUserIsAnonymous() throws Exception {

        mockMvc.perform(post(MY_SCHEDULE_URL + "/lessons/" + LESSON_ID + "/cancel").with(csrf()))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl(LOGIN_URL));

        verifyNoInteractions(lessonService);

    }

    private static RequestPostProcessor loggedIn(String... roles) {
        return user(currentUser(USERNAME, roles));
    }

}
