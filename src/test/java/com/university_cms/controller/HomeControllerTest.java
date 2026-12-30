package com.university_cms.controller;

import com.university_cms.config.SecurityConfig;
import com.university_cms.controller.enums.MenuSection;
import com.university_cms.dto.row.university.GroupOption;
import com.university_cms.service.university.StudentService;
import com.university_cms.service.user.CurrentUser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

/**
 * The logged-in users are CurrentUser objects, as DatabaseUserDetailsService gives them after the login: the home page
 * reads the id of the account from them.
 */
@WebMvcTest(HomeController.class)
@Import(SecurityConfig.class)
class HomeControllerTest {

    private static final CurrentUser STUDENT = currentUser(21L, "olena.shevchenko@university.example", "ROLE_STUDENT");
    private static final CurrentUser OWNER   = currentUser(1L, "owner@university.example", "ROLE_OWNER");
    private static final CurrentUser ADMIN   = currentUser(2L, "admin@university.example", "ROLE_ADMIN");
    private static final CurrentUser STAFF   = currentUser(3L, "staff@university.example", "ROLE_STAFF");
    private static final CurrentUser TEACHER = currentUser(4L, "teacher@university.example", "ROLE_TEACHER");

    private static final GroupOption FIT_107 = new GroupOption(5L, "FIT-107");

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private StudentService studentService;

    @Test
    void home_shouldShowOwnGroupWithLinkToItsPage_whenStudentIsInGroup() throws Exception {

        when(studentService.findOwnGroup(STUDENT.getId())).thenReturn(Optional.of(FIT_107));

        mockMvc.perform(get("/").with(user(STUDENT)))
                .andExpect(status().isOk())
                .andExpect(model().attribute(HomeController.OWN_GROUP_ATTRIBUTE, FIT_107))
                .andExpect(content().string(containsString("Your group:")))
                .andExpect(content().string(containsString("href=\"/groups/" + FIT_107.id() + "\"")))
                .andExpect(content().string(containsString(FIT_107.displayName())))
                .andExpect(content().string(not(containsString("You are not in a group yet"))));

    }

    @Test
    void home_shouldShowMessageAboutDeanOffice_whenStudentHasNoGroup() throws Exception {

        when(studentService.findOwnGroup(STUDENT.getId())).thenReturn(Optional.empty());

        mockMvc.perform(get("/").with(user(STUDENT)))
                .andExpect(status().isOk())
                .andExpect(model().attributeDoesNotExist(HomeController.OWN_GROUP_ATTRIBUTE))
                .andExpect(content().string(containsString("You are not in a group yet. Contact the dean")))
                .andExpect(content().string(not(containsString("Your group:"))));

    }

    @ParameterizedTest
    @MethodSource("usersWhoAreNotStudents")
    void home_shouldNeitherLookForGroupNorShowIt_whenUserIsNotStudent(CurrentUser currentUser) throws Exception {

        mockMvc.perform(get("/").with(user(currentUser)))
                .andExpect(status().isOk())
                .andExpect(model().attributeDoesNotExist(HomeController.OWN_GROUP_ATTRIBUTE))
                .andExpect(content().string(not(containsString("Your group:"))))
                .andExpect(content().string(not(containsString("You are not in a group yet"))));

        verify(studentService, never()).findOwnGroup(any());

    }

    @Test
    void home_shouldReturnIndexViewWithMenuGroups_whenRootPageIsRequested() throws Exception {

        mockMvc.perform(get("/").with(user(ADMIN)))
                .andExpect(status().isOk())
                .andExpect(view().name(HomeController.HOME_VIEW))
                .andExpect(model().attribute(MenuAdvice.MENU_GROUPS_ATTRIBUTE, MenuSection.byGroup(ADMIN.getRoles())));

    }

    @Test
    void home_shouldRenderEveryMenuGroupAsDropdown_whenNavbarIsRendered() throws Exception {

        mockMvc.perform(get("/").with(user(ADMIN)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Reference data")))
                .andExpect(content().string(containsString("People")))
                .andExpect(content().string(containsString("Schedule")))
                .andExpect(content().string(containsString("class=\"nav-item dropdown\"")));

    }

    @Test
    void home_shouldRenderLinkToEverySectionOfAdmin_whenPageIsOpened() throws Exception {

        var result = mockMvc.perform(get("/").with(user(ADMIN)))
                .andExpect(status().isOk());

        for (MenuSection section : MenuSection.values()) {
            if (section.isAllowedFor(ADMIN.getRoles())) {
                result.andExpect(content().string(containsString("href=\"" + section.getPath() + "\"")));
            }
        }

    }

    @Test
    void home_shouldShowMyCoursesOnlyToTeacher_whenAdminOrTeacherOpensPage() throws Exception {

        String myCoursesLink = "href=\"" + MenuSection.MY_COURSES.getPath() + "\"";

        mockMvc.perform(get("/").with(user(ADMIN)))
                .andExpect(content().string(not(containsString(myCoursesLink))));
        mockMvc.perform(get("/").with(user(TEACHER)))
                .andExpect(content().string(containsString(myCoursesLink)));

    }

    @Test
    void home_shouldShowMyScheduleOnlyToStudentAndTeacher_whenUserOpensPage() throws Exception {

        String myScheduleLink = "href=\"" + MenuSection.MY_SCHEDULE.getPath() + "\"";

        when(studentService.findOwnGroup(STUDENT.getId())).thenReturn(Optional.empty());

        mockMvc.perform(get("/").with(user(STUDENT)))
                .andExpect(content().string(containsString(myScheduleLink)));
        mockMvc.perform(get("/").with(user(TEACHER)))
                .andExpect(content().string(containsString(myScheduleLink)));

        for (CurrentUser currentUser : List.of(OWNER, ADMIN, STAFF)) {
            mockMvc.perform(get("/").with(user(currentUser)))
                    .andExpect(content().string(not(containsString(myScheduleLink))));
        }

    }

    @Test
    void home_shouldShowWelcomePageWithoutLookingForGroup_whenUserIsAnonymous() throws Exception {

        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(view().name(HomeController.WELCOME_VIEW))
                .andExpect(content().string(containsString("href=\"/login\"")))
                .andExpect(content().string(containsString("href=\"/register\"")))
                .andExpect(content().string(containsString("href=\"/courses\"")))
                .andExpect(content().string(not(containsString("Your group:"))));

        verify(studentService, never()).findOwnGroup(any());

    }

    @Test
    void appCss_shouldBeServed_whenRequested() throws Exception {

        mockMvc.perform(get("/css/app.css"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(".menu-groups")));

    }

    @Test
    void bootstrapWebJar_shouldBeServed_whenPathHasNoVersion() throws Exception {

        mockMvc.perform(get("/webjars/bootstrap/css/bootstrap.min.css"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/webjars/bootstrap/js/bootstrap.bundle.min.js"))
                .andExpect(status().isOk());

    }

    @Test
    void home_shouldShowMyScheduleButNotLessons_whenUserIsStudent() throws Exception {

        mockMvc.perform(get("/").with(user(STUDENT)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("href=\"/my-schedule\"")))
                .andExpect(content().string(not(containsString("href=\"/lessons\""))))
                .andExpect(content().string(containsString("href=\"/subjects\"")))
                .andExpect(content().string(containsString("href=\"/teachers\"")))
                .andExpect(content().string(not(containsString("href=\"/faculties\""))))
                .andExpect(content().string(not(containsString("href=\"/students\""))));

    }

    @Test
    void home_shouldShowUserLinkAndLogoutButtonInsteadOfEmail_whenUserIsLoggedIn() throws Exception {

        mockMvc.perform(get("/").with(user(STAFF)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("href=\"/profile\"")))
                .andExpect(content().string(containsString("action=\"/logout\"")))
                .andExpect(content().string(not(containsString(STAFF.getUsername()))))
                .andExpect(content().string(not(containsString("(Staff)"))));

    }

    private static Stream<CurrentUser> usersWhoAreNotStudents() {
        return Stream.of(OWNER, ADMIN, STAFF, TEACHER);
    }

    private static CurrentUser currentUser(Long id, String email, String... authorities) {
        return new CurrentUser(id, email, "hash", AuthorityUtils.createAuthorityList(authorities), true);
    }

}
