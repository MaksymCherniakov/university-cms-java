package com.university_cms.config;

import com.university_cms.controller.enums.MenuSection;
import com.university_cms.controller.user.LoginController;
import com.university_cms.model.enums.RoleName;
import com.university_cms.service.schedule.LessonService;
import com.university_cms.service.schedule.RoomService;
import com.university_cms.service.schedule.TimeSlotService;
import com.university_cms.service.university.DepartmentService;
import com.university_cms.service.university.FacultyService;
import com.university_cms.service.university.GroupService;
import com.university_cms.service.university.StudentService;
import com.university_cms.service.university.SubjectService;
import com.university_cms.service.university.TeacherService;
import com.university_cms.service.user.UserService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.EnumSet;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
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
@Import(SecurityConfig.class)
class SecurityConfigTest {

    /**
     * Pages of reference data, teachers and students: STAFF, ADMIN and OWNER. The lists of subjects and groups are not
     * here: every logged-in user can read them (US-57, US-59).
     */
    private static final String STAFF_PAGES = "/faculties,/departments,/rooms,/time-slots,/teachers,/students";

    private static final String LOGIN_URL = "/login";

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
    private RoomService roomService;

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

    // Public resources

    @Test
    void login_shouldShowLoginPage_whenUserIsAnonymous() throws Exception {

        mockMvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(view().name(LoginController.LOGIN_VIEW));

    }

    @ParameterizedTest
    @ValueSource(strings = {"/css/app.css", "/js/subject-modal.js", "/webjars/bootstrap/css/bootstrap.min.css"})
    void staticResources_shouldBeAvailable_whenUserIsAnonymous(String path) throws Exception {

        mockMvc.perform(get(path))
                .andExpect(status().isOk());

    }

    // Anonymous user sees only the login page (US-5)

    @ParameterizedTest
    @ValueSource(strings = {"/", "/lessons", "/faculties", "/departments", "/subjects", "/groups", "/rooms",
            "/time-slots", "/teachers", "/students", "/admin/users"})
    void page_shouldRedirectToLogin_whenUserIsAnonymous(String path) throws Exception {

        mockMvc.perform(get(path))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl(LOGIN_URL));

    }

    // Home page and schedule: any logged-in user

    @ParameterizedTest
    @ValueSource(strings = {"OWNER", "ADMIN", "STAFF", "TEACHER", "STUDENT"})
    void homeAndLessons_shouldBeAvailable_whenUserHasAnyRole(String role) throws Exception {

        mockMvc.perform(get("/").with(user("test").roles(role)))
                .andExpect(status().isOk());
        mockMvc.perform(get("/lessons").with(user("test").roles(role)))
                .andExpect(status().isOk());

    }

    // Reference data, groups, teachers and students: STAFF, ADMIN, OWNER

    @ParameterizedTest
    @ValueSource(strings = {"OWNER", "ADMIN", "STAFF"})
    void staffPages_shouldBeAvailable_whenUserIsStaffAdminOrOwner(String role) throws Exception {

        for (String path : STAFF_PAGES.split(",")) {
            mockMvc.perform(get(path).with(user("test").roles(role)))
                    .andExpect(status().isOk());
        }

    }

    @ParameterizedTest
    @ValueSource(strings = {"TEACHER", "STUDENT"})
    void staffPages_shouldReturnForbidden_whenUserIsTeacherOrStudent(String role) throws Exception {

        for (String path : STAFF_PAGES.split(",")) {
            mockMvc.perform(get(path).with(user("test").roles(role)))
                    .andExpect(status().isForbidden());
        }

    }

    // Subjects: everyone reads the list, only STAFF, ADMIN and OWNER open the other pages (US-57)

    @ParameterizedTest
    @ValueSource(strings = {"OWNER", "ADMIN", "STAFF", "TEACHER", "STUDENT"})
    void subjectsList_shouldBeAvailable_whenUserHasAnyRole(String role) throws Exception {

        mockMvc.perform(get("/subjects").with(user("test").roles(role)))
                .andExpect(status().isOk());

    }

    @ParameterizedTest
    @ValueSource(strings = {"TEACHER", "STUDENT"})
    void subjectsChanges_shouldReturnForbidden_whenUserIsTeacherOrStudent(String role) throws Exception {

        mockMvc.perform(post("/subjects").with(user("test").roles(role)).with(csrf()))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/subjects/1").with(user("test").roles(role)).with(csrf()))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/subjects/1/delete").with(user("test").roles(role)).with(csrf()))
                .andExpect(status().isForbidden());

    }

    /** Only ADMIN and OWNER delete subjects (US-53); STAFF creates and changes them, but does not delete. */
    @Test
    void subjectsDelete_shouldReturnForbidden_whenUserIsStaff() throws Exception {

        mockMvc.perform(post("/subjects/1/delete").with(user("test").roles("STAFF")).with(csrf()))
                .andExpect(status().isForbidden());

    }

    @ParameterizedTest
    @ValueSource(strings = {"ADMIN", "OWNER"})
    void subjectsDelete_shouldRedirectToList_whenUserIsAdminOrOwner(String role) throws Exception {

        mockMvc.perform(post("/subjects/1/delete").with(user("test").roles(role)).with(csrf()))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl("/subjects"));

    }

    // Groups: everyone reads the list, only STAFF, ADMIN and OWNER change groups (US-59)

    @ParameterizedTest
    @ValueSource(strings = {"OWNER", "ADMIN", "STAFF", "TEACHER", "STUDENT"})
    void groupsList_shouldBeAvailable_whenUserHasAnyRole(String role) throws Exception {

        mockMvc.perform(get("/groups").with(user("test").roles(role)))
                .andExpect(status().isOk());

    }

    @ParameterizedTest
    @ValueSource(strings = {"TEACHER", "STUDENT"})
    void groupsChanges_shouldReturnForbidden_whenUserIsTeacherOrStudent(String role) throws Exception {

        mockMvc.perform(post("/groups").with(user("test").roles(role)).with(csrf()))
                .andExpect(status().isForbidden());

    }

    // Admin panel: ADMIN and OWNER

    @ParameterizedTest
    @ValueSource(strings = {"STAFF", "TEACHER", "STUDENT"})
    void adminPages_shouldReturnForbidden_whenUserIsNotAdminOrOwner(String role) throws Exception {

        mockMvc.perform(get("/admin/users").with(user("test").roles(role)))
                .andExpect(status().isForbidden());

    }

    @ParameterizedTest
    @ValueSource(strings = {"ADMIN", "OWNER"})
    void adminPages_shouldBeAvailable_whenUserIsAdminOrOwner(String role) throws Exception {

        mockMvc.perform(get("/admin/users").with(user("test").roles(role)))
                .andExpect(status().isOk());

    }

    // Several roles: the rights are added together (SPEC section 2)

    @Test
    void staffPages_shouldBeAvailable_whenUserIsTeacherAndStaff() throws Exception {

        mockMvc.perform(get("/faculties").with(user("test").roles("TEACHER", "STAFF")))
                .andExpect(status().isOk());

    }

    // The menu and the rules are the same: a link is shown exactly when the page is open for the role

    @ParameterizedTest
    @ValueSource(strings = {"OWNER", "ADMIN", "STAFF", "TEACHER", "STUDENT"})
    void menuSection_shouldMatchAccessRule_whenRoleOpensEverySectionOfMenu(String role) throws Exception {

        for (MenuSection section : MenuSection.values()) {
            boolean shownInMenu = section.isAllowedFor(EnumSet.of(RoleName.valueOf(role)));
            int expectedStatus = shownInMenu ? 200 : 403;

            mockMvc.perform(get(section.getPath()).with(user("test").roles(role)))
                    .andExpect(status().is(expectedStatus));
        }

    }

    @Test
    void login_shouldShowNoMenuAndNoLogoutButton_whenUserIsAnonymous() throws Exception {

        mockMvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("nav-item dropdown"))))
                .andExpect(content().string(not(containsString("action=\"/logout\""))));

    }

    // Logout and CSRF

    @Test
    void logout_shouldRedirectToLoginPage_whenUserIsLoggedIn() throws Exception {

        mockMvc.perform(post("/logout").with(user("test").roles("STUDENT")).with(csrf()))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl("/login?logout"));

    }

    @Test
    void logout_shouldReturnForbidden_whenCsrfTokenIsMissing() throws Exception {

        mockMvc.perform(post("/logout").with(user("test").roles("STUDENT")))
                .andExpect(status().isForbidden());

    }

}
