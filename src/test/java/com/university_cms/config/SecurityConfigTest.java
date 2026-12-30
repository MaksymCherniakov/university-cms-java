package com.university_cms.config;

import com.university_cms.controller.enums.MenuSection;
import com.university_cms.controller.user.LoginController;
import com.university_cms.dto.view.university.GroupDetails;
import com.university_cms.dto.view.university.TeacherWithSubjects;
import com.university_cms.model.enums.RoleName;
import com.university_cms.service.schedule.LessonService;
import com.university_cms.service.schedule.RoomService;
import com.university_cms.service.schedule.ScheduleService;
import com.university_cms.service.schedule.TimeSlotService;
import com.university_cms.service.university.DepartmentService;
import com.university_cms.service.university.FacultyService;
import com.university_cms.service.university.GroupService;
import com.university_cms.service.university.StudentService;
import com.university_cms.service.university.SubjectService;
import com.university_cms.service.university.TeacherService;
import com.university_cms.service.time.CurrentDate;
import com.university_cms.service.user.UserService;
import com.university_cms.service.user.PasswordService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.util.EnumSet;
import java.util.List;

import static com.university_cms.security.TestCurrentUsers.currentUser;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

/**
 * Checks every access rule of SecurityConfig, one group of tests per rule (SPEC section 2). The services are mocks:
 * they return empty lists, which is enough, because here only the status of the response matters.
 */
@WebMvcTest
@Import({SecurityConfig.class, CurrentDate.class})
class SecurityConfigTest {

    private static final String FACULTIES_URL = "/faculties";

    private static final String[] STAFF_PAGES =
            {FACULTIES_URL, "/departments", "/rooms", "/time-slots", "/students"};

    private static final String USERNAME = "test";

    private static final String HOME_URL           = "/";
    private static final String LOGIN_URL          = "/login";
    private static final String LOGOUT_URL         = "/logout";
    private static final String LOGOUT_SUCCESS_URL = LOGIN_URL + "?logout";
    private static final String LESSONS_URL        = "/lessons";
    private static final String ADMIN_USERS_URL    = "/admin/users";

    private static final String REGISTER_URL       = "/register";
    private static final String PASSWORD_URL       = "/password";
    private static final String COURSES_URL        = "/courses";
    private static final String SUBJECTS_URL       = "/subjects";
    private static final String SUBJECT_URL        = SUBJECTS_URL + "/1";
    private static final String SUBJECT_DELETE_URL = SUBJECT_URL + "/delete";

    private static final GroupDetails FIT_107 =
            new GroupDetails(1L, "FIT", "107", "Faculty of IT", List.of(), List.of());

    private static final String GROUPS_URL = "/groups";
    private static final String GROUP_URL  = GROUPS_URL + "/" + FIT_107.id();
    private static final String GROUP_DELETE_URL = GROUP_URL + "/delete";

    private static final TeacherWithSubjects PETRENKO = new TeacherWithSubjects(1L, "Ivan", "Petrenko",
            "ivan.petrenko@example.com", "Software Engineering", true, List.of());

    private static final String TEACHERS_URL        = "/teachers";
    private static final String TEACHER_URL         = TEACHERS_URL + "/" + PETRENKO.id();
    private static final String TEACHER_DELETE_URL  = TEACHER_URL + "/delete";
    private static final String MY_COURSES_URL      = "/my-courses";
    private static final String MY_SCHEDULE_URL     = "/my-schedule";

    private static final String STUDENTS_URL       = "/students";
    private static final String STUDENT_URL        = STUDENTS_URL + "/1";
    private static final String STUDENT_DELETE_URL = STUDENT_URL + "/delete";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private DepartmentService departmentService;

    @MockitoBean
    private FacultyService facultyService;

    @MockitoBean
    private GroupService groupService;

    @MockitoBean
    private LessonService lessonService;

    @MockitoBean
    private PasswordService passwordService;

    @MockitoBean
    private RoomService roomService;

    @MockitoBean
    private ScheduleService scheduleService;

    @MockitoBean
    private StudentService studentService;

    @MockitoBean
    private SubjectService subjectService;

    @MockitoBean
    private TeacherService teacherService;

    @MockitoBean
    private TimeSlotService timeSlotService;

    @MockitoBean
    private UserService userService;

    @BeforeEach
    void stubEmptyStudentPage() {
        when(studentService.findPage(StudentService.ALL_GROUPS, 0)).thenReturn(Page.empty());
    }

    @Test
    void login_shouldShowLoginPage_whenUserIsAnonymous() throws Exception {

        mockMvc.perform(get(LOGIN_URL))
                .andExpect(status().isOk())
                .andExpect(view().name(LoginController.LOGIN_VIEW));

    }

    @ParameterizedTest
    @ValueSource(strings = {"/css/app.css", "/js/subject-modal.js", "/webjars/bootstrap/css/bootstrap.min.css"})
    void staticResources_shouldBeAvailable_whenUserIsAnonymous(String path) throws Exception {

        mockMvc.perform(get(path))
                .andExpect(status().isOk());

    }

    @ParameterizedTest
    @ValueSource(strings = {"/lessons", "/faculties", "/departments", "/subjects", "/groups", "/rooms",
            "/time-slots", "/teachers", "/students", "/admin/users", "/my-courses", "/my-schedule"})
    void page_shouldRedirectToLogin_whenUserIsAnonymous(String path) throws Exception {

        mockMvc.perform(get(path))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl(LOGIN_URL));

    }

    @Test
    void home_shouldShowWelcomePage_whenUserIsAnonymous() throws Exception {

        mockMvc.perform(get(HOME_URL))
                .andExpect(status().isOk());

    }

    @ParameterizedTest
    @ValueSource(strings = {"OWNER", "ADMIN", "STAFF", "TEACHER", "STUDENT"})
    void home_shouldBeAvailable_whenUserHasAnyRole(String role) throws Exception {

        mockMvc.perform(get(HOME_URL).with(loggedIn(role)))
                .andExpect(status().isOk());

    }

    @ParameterizedTest
    @ValueSource(strings = {"OWNER", "ADMIN", "STAFF"})
    void lessons_shouldBeAvailable_whenUserIsStaffAdminOrOwner(String role) throws Exception {

        mockMvc.perform(get(LESSONS_URL).with(loggedIn(role)))
                .andExpect(status().isOk());

    }

    @ParameterizedTest
    @ValueSource(strings = {"TEACHER", "STUDENT"})
    void lessons_shouldReturnForbidden_whenUserIsTeacherOrStudent(String role) throws Exception {

        mockMvc.perform(get(LESSONS_URL).with(loggedIn(role)))
                .andExpect(status().isForbidden());
        mockMvc.perform(post(LESSONS_URL).with(loggedIn(role)).with(csrf()))
                .andExpect(status().isForbidden());
        mockMvc.perform(post(LESSONS_URL + "/1/cancel").with(loggedIn(role)).with(csrf()))
                .andExpect(status().isForbidden());

    }

    @ParameterizedTest
    @ValueSource(strings = {"OWNER", "ADMIN", "STAFF"})
    void staffPages_shouldBeAvailable_whenUserIsStaffAdminOrOwner(String role) throws Exception {

        for (String path : STAFF_PAGES) {
            mockMvc.perform(get(path).with(loggedIn(role)))
                    .andExpect(status().isOk());
        }

    }

    @ParameterizedTest
    @ValueSource(strings = {"TEACHER", "STUDENT"})
    void staffPages_shouldReturnForbidden_whenUserIsTeacherOrStudent(String role) throws Exception {

        for (String path : STAFF_PAGES) {
            mockMvc.perform(get(path).with(loggedIn(role)))
                    .andExpect(status().isForbidden());
        }

    }

    @ParameterizedTest
    @ValueSource(strings = {"OWNER", "ADMIN", "STAFF", "TEACHER", "STUDENT"})
    void subjectsList_shouldBeAvailable_whenUserHasAnyRole(String role) throws Exception {

        mockMvc.perform(get(SUBJECTS_URL).with(loggedIn(role)))
                .andExpect(status().isOk());

    }

    @ParameterizedTest
    @ValueSource(strings = {"TEACHER", "STUDENT"})
    void subjectsChanges_shouldReturnForbidden_whenUserIsTeacherOrStudent(String role) throws Exception {

        mockMvc.perform(post(SUBJECTS_URL).with(loggedIn(role)).with(csrf()))
                .andExpect(status().isForbidden());
        mockMvc.perform(post(SUBJECT_URL).with(loggedIn(role)).with(csrf()))
                .andExpect(status().isForbidden());
        mockMvc.perform(post(SUBJECT_DELETE_URL).with(loggedIn(role)).with(csrf()))
                .andExpect(status().isForbidden());

    }

    @Test
    void subjectsDelete_shouldReturnForbidden_whenUserIsStaff() throws Exception {

        mockMvc.perform(post(SUBJECT_DELETE_URL).with(loggedIn(RoleName.STAFF.name())).with(csrf()))
                .andExpect(status().isForbidden());

    }

    @ParameterizedTest
    @ValueSource(strings = {"ADMIN", "OWNER"})
    void subjectsDelete_shouldRedirectToList_whenUserIsAdminOrOwner(String role) throws Exception {

        mockMvc.perform(post(SUBJECT_DELETE_URL).with(loggedIn(role)).with(csrf()))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl(SUBJECTS_URL));

    }

    @ParameterizedTest
    @ValueSource(strings = {"OWNER", "ADMIN", "STAFF", "TEACHER", "STUDENT"})
    void groupsList_shouldBeAvailable_whenUserHasAnyRole(String role) throws Exception {

        mockMvc.perform(get(GROUPS_URL).with(loggedIn(role)))
                .andExpect(status().isOk());

    }

    @ParameterizedTest
    @ValueSource(strings = {"OWNER", "ADMIN", "STAFF", "TEACHER", "STUDENT"})
    void groupPage_shouldBeAvailable_whenUserHasAnyRole(String role) throws Exception {

        when(groupService.findDetails(FIT_107.id())).thenReturn(FIT_107);

        mockMvc.perform(get(GROUP_URL).with(loggedIn(role)))
                .andExpect(status().isOk());

    }

    @Test
    void register_shouldBeAvailable_whenUserIsAnonymous() throws Exception {

        mockMvc.perform(get(REGISTER_URL))
                .andExpect(status().isOk());

    }

    @Test
    void password_shouldRedirectToLogin_whenUserIsAnonymous() throws Exception {

        mockMvc.perform(get(PASSWORD_URL))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl(LOGIN_URL));

    }

    @ParameterizedTest
    @ValueSource(strings = {"OWNER", "ADMIN", "STAFF", "TEACHER", "STUDENT"})
    void password_shouldBeAvailable_whenUserHasAnyRole(String role) throws Exception {

        mockMvc.perform(get(PASSWORD_URL).with(loggedIn(role)))
                .andExpect(status().isOk());

    }

    @Test
    void courses_shouldBeAvailable_whenUserIsAnonymous() throws Exception {

        mockMvc.perform(get(COURSES_URL))
                .andExpect(status().isOk());

    }

    @ParameterizedTest
    @ValueSource(strings = {"OWNER", "ADMIN", "STAFF", "TEACHER", "STUDENT"})
    void courses_shouldRedirectToSubjects_whenUserHasAnyRole(String role) throws Exception {

        mockMvc.perform(get(COURSES_URL).with(loggedIn(role)))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl(SUBJECTS_URL));

    }

    @Test
    void courses_shouldRedirectToLogin_whenAnonymousUserSendsPost() throws Exception {

        mockMvc.perform(post(COURSES_URL).with(csrf()))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl(LOGIN_URL));

    }

    @ParameterizedTest
    @ValueSource(strings = {SUBJECTS_URL, SUBJECT_URL, SUBJECT_DELETE_URL})
    void subjectsPost_shouldRedirectToLogin_whenUserIsAnonymous(String path) throws Exception {

        mockMvc.perform(post(path).with(csrf()))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl(LOGIN_URL));

    }

    @Test
    void courses_shouldShowOnlyCoursesAndLoginInMenu_whenUserIsAnonymous() throws Exception {

        mockMvc.perform(get(COURSES_URL))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("href=\"" + LOGIN_URL + "\"")))
                .andExpect(content().string(not(containsString("nav-item dropdown"))))
                .andExpect(content().string(not(containsString("action=\"" + LOGOUT_URL + "\""))));

    }

    @Test
    void groupPage_shouldRedirectToLogin_whenUserIsAnonymous() throws Exception {

        mockMvc.perform(get(GROUP_URL))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl(LOGIN_URL));

    }

    @ParameterizedTest
    @ValueSource(strings = {"TEACHER", "STUDENT"})
    void groupsChanges_shouldReturnForbidden_whenUserIsTeacherOrStudent(String role) throws Exception {

        mockMvc.perform(post(GROUPS_URL).with(loggedIn(role)).with(csrf()))
                .andExpect(status().isForbidden());
        mockMvc.perform(post(GROUP_URL).with(loggedIn(role)).with(csrf()))
                .andExpect(status().isForbidden());
        mockMvc.perform(post(GROUP_URL + "/students").with(loggedIn(role)).with(csrf()))
                .andExpect(status().isForbidden());
        mockMvc.perform(post(GROUP_URL + "/students/1/remove").with(loggedIn(role)).with(csrf()))
                .andExpect(status().isForbidden());
        mockMvc.perform(post(GROUP_DELETE_URL).with(loggedIn(role)).with(csrf()))
                .andExpect(status().isForbidden());

    }

    @Test
    void groupsDelete_shouldReturnForbidden_whenUserIsStaff() throws Exception {

        mockMvc.perform(post(GROUP_DELETE_URL).with(loggedIn(RoleName.STAFF.name())).with(csrf()))
                .andExpect(status().isForbidden());

    }

    @ParameterizedTest
    @ValueSource(strings = {"ADMIN", "OWNER"})
    void groupsDelete_shouldRedirectToList_whenUserIsAdminOrOwner(String role) throws Exception {

        mockMvc.perform(post(GROUP_DELETE_URL).with(loggedIn(role)).with(csrf()))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl(GROUPS_URL));

    }

    @ParameterizedTest
    @ValueSource(strings = {"OWNER", "ADMIN", "STAFF", "TEACHER", "STUDENT"})
    void teachersList_shouldBeAvailable_whenUserHasAnyRole(String role) throws Exception {

        mockMvc.perform(get(TEACHERS_URL).with(loggedIn(role)))
                .andExpect(status().isOk());

    }

    @ParameterizedTest
    @ValueSource(strings = {"OWNER", "ADMIN", "STAFF", "TEACHER", "STUDENT"})
    void teacherPage_shouldBeAvailable_whenUserHasAnyRole(String role) throws Exception {

        when(teacherService.findWithSubjects(PETRENKO.id())).thenReturn(PETRENKO);

        mockMvc.perform(get(TEACHER_URL).with(loggedIn(role)))
                .andExpect(status().isOk());

    }

    @ParameterizedTest
    @ValueSource(strings = {"TEACHER", "STUDENT"})
    void teachersCreate_shouldReturnForbidden_whenUserIsTeacherOrStudent(String role) throws Exception {

        mockMvc.perform(post(TEACHERS_URL).with(loggedIn(role)).with(csrf()))
                .andExpect(status().isForbidden());

    }

    @Test
    void teachersDelete_shouldReturnForbidden_whenUserIsStaff() throws Exception {

        mockMvc.perform(post(TEACHER_DELETE_URL).with(loggedIn(RoleName.STAFF.name())).with(csrf()))
                .andExpect(status().isForbidden());

    }

    @ParameterizedTest
    @ValueSource(strings = {"ADMIN", "OWNER"})
    void teachersDelete_shouldRedirectToList_whenUserIsAdminOrOwner(String role) throws Exception {

        mockMvc.perform(post(TEACHER_DELETE_URL).with(loggedIn(role)).with(csrf()))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl(TEACHERS_URL));

    }

    @Test
    void myCourses_shouldBeAvailable_whenUserIsTeacher() throws Exception {

        mockMvc.perform(get(MY_COURSES_URL).with(loggedIn(RoleName.TEACHER.name())))
                .andExpect(status().isOk());

    }

    @ParameterizedTest
    @ValueSource(strings = {"OWNER", "ADMIN", "STAFF", "STUDENT"})
    void myCourses_shouldReturnForbidden_whenUserIsNotTeacher(String role) throws Exception {

        mockMvc.perform(get(MY_COURSES_URL).with(loggedIn(role)))
                .andExpect(status().isForbidden());

    }

    @ParameterizedTest
    @ValueSource(strings = {"STUDENT", "TEACHER"})
    void mySchedule_shouldBeAvailable_whenUserIsStudentOrTeacher(String role) throws Exception {

        mockMvc.perform(get(MY_SCHEDULE_URL).with(loggedIn(role)))
                .andExpect(status().isOk());

    }

    @ParameterizedTest
    @ValueSource(strings = {"OWNER", "ADMIN", "STAFF"})
    void mySchedule_shouldReturnForbidden_whenUserIsNotStudentAndNotTeacher(String role) throws Exception {

        mockMvc.perform(get(MY_SCHEDULE_URL).with(loggedIn(role)))
                .andExpect(status().isForbidden());

    }

    @Test
    void teacherPage_shouldRedirectToLogin_whenUserIsAnonymous() throws Exception {

        mockMvc.perform(get(TEACHER_URL))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl(LOGIN_URL));

    }

    // Students: STAFF, ADMIN and OWNER; TEACHER and STUDENT see the students of a group on its page only

    @ParameterizedTest
    @ValueSource(strings = {"TEACHER", "STUDENT"})
    void studentsChanges_shouldReturnForbidden_whenUserIsTeacherOrStudent(String role) throws Exception {

        for (String path : List.of(STUDENTS_URL, STUDENT_URL, STUDENT_DELETE_URL, STUDENT_URL + "/group",
                STUDENT_URL + "/group/remove")) {
            mockMvc.perform(post(path).with(loggedIn(role)).with(csrf()))
                    .andExpect(status().isForbidden());
        }

    }

    @ParameterizedTest
    @ValueSource(strings = {STUDENTS_URL, STUDENT_DELETE_URL, STUDENT_URL + "/group"})
    void studentsChanges_shouldRedirectToLogin_whenUserIsAnonymous(String path) throws Exception {

        mockMvc.perform(post(path).with(csrf()))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl(LOGIN_URL));

    }

    @Test
    void studentsDelete_shouldReturnForbidden_whenUserIsStaff() throws Exception {

        mockMvc.perform(post(STUDENT_DELETE_URL).with(loggedIn(RoleName.STAFF.name())).with(csrf()))
                .andExpect(status().isForbidden());

    }

    @ParameterizedTest
    @ValueSource(strings = {"ADMIN", "OWNER"})
    void studentsDelete_shouldRedirectToList_whenUserIsAdminOrOwner(String role) throws Exception {

        mockMvc.perform(post(STUDENT_DELETE_URL).with(loggedIn(role)).with(csrf()))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl(STUDENTS_URL + "?group=" + StudentService.ALL_GROUPS + "&page=0"));

    }

    // Admin panel: ADMIN and OWNER

    @ParameterizedTest
    @ValueSource(strings = {"STAFF", "TEACHER", "STUDENT"})
    void adminPages_shouldReturnForbidden_whenUserIsNotAdminOrOwner(String role) throws Exception {

        mockMvc.perform(get(ADMIN_USERS_URL).with(loggedIn(role)))
                .andExpect(status().isForbidden());

    }

    @ParameterizedTest
    @ValueSource(strings = {"ADMIN", "OWNER"})
    void adminPages_shouldBeAvailable_whenUserIsAdminOrOwner(String role) throws Exception {

        mockMvc.perform(get(ADMIN_USERS_URL).with(loggedIn(role)))
                .andExpect(status().isOk());

    }

    @Test
    void staffPages_shouldBeAvailable_whenUserIsTeacherAndStaff() throws Exception {

        mockMvc.perform(get(FACULTIES_URL).with(loggedIn(RoleName.TEACHER.name(), RoleName.STAFF.name())))
                .andExpect(status().isOk());

    }

    @ParameterizedTest
    @ValueSource(strings = {"OWNER", "ADMIN", "STAFF", "TEACHER", "STUDENT"})
    void menuSection_shouldMatchAccessRule_whenRoleOpensEverySectionOfMenu(String role) throws Exception {

        for (MenuSection section : MenuSection.values()) {
            boolean shownInMenu = section.isAllowedFor(EnumSet.of(RoleName.valueOf(role)));
            int expectedStatus = shownInMenu ? 200 : 403;

            mockMvc.perform(get(section.getPath()).with(loggedIn(role)))
                    .andExpect(status().is(expectedStatus));
        }

    }

    @Test
    void login_shouldShowNoMenuAndNoLogoutButton_whenUserIsAnonymous() throws Exception {

        mockMvc.perform(get(LOGIN_URL))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("nav-item dropdown"))))
                .andExpect(content().string(not(containsString("action=\"" + LOGOUT_URL + "\""))));

    }

    // Logout and CSRF

    @Test
    void logout_shouldRedirectToLoginPage_whenUserIsLoggedIn() throws Exception {

        mockMvc.perform(post(LOGOUT_URL).with(loggedIn(RoleName.STUDENT.name())).with(csrf()))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl(LOGOUT_SUCCESS_URL));

    }

    @Test
    void logout_shouldReturnForbidden_whenCsrfTokenIsMissing() throws Exception {

        mockMvc.perform(post(LOGOUT_URL).with(loggedIn(RoleName.STUDENT.name())))
                .andExpect(status().isForbidden());

    }

    private static RequestPostProcessor loggedIn(String... roles) {
        return user(currentUser(USERNAME, roles));
    }

}
