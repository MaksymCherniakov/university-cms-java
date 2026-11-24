package com.university_cms.controller.university;

import com.university_cms.config.SecurityConfig;
import com.university_cms.dto.row.university.GroupRow;
import com.university_cms.dto.row.university.StudentRow;
import com.university_cms.dto.row.university.SubjectRow;
import com.university_cms.dto.view.university.GroupDetails;
import com.university_cms.service.university.GroupService;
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

import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@WebMvcTest(GroupController.class)
@Import(SecurityConfig.class)
class GroupControllerTest {

    private static final String USERNAME = "test";
    private static final String STUDENT  = "STUDENT";

    private static final String LOGIN_URL = "/login";
    private static final String LIST_URL  = "/groups";

    private static final GroupRow FIT_107 =
            new GroupRow(1L, "FIT", "107", "Faculty of Information Technology", 25L);
    private static final GroupRow ECO_201 =
            new GroupRow(2L, "ECO", "201", "Faculty of Economics", 0L);

    private static final StudentRow INACTIVE_STUDENT = new StudentRow(10L, "Andrii", "Bondar",
            "andrii.bondar@test.example", FIT_107.facultyShortName(), FIT_107.name(), false);
    private static final StudentRow ACTIVE_STUDENT = new StudentRow(11L, "Olena", "Shevchenko",
            "olena.shevchenko@test.example", FIT_107.facultyShortName(), FIT_107.name(), true);

    private static final SubjectRow DATABASES =
            new SubjectRow(20L, "DB-101", "Databases", 30L, "Software Engineering");

    /** FIT-107 with students and subjects; ECO-201 has neither. */
    private static final GroupDetails FIT_107_DETAILS =
            details(FIT_107, List.of(INACTIVE_STUDENT, ACTIVE_STUDENT), List.of(DATABASES));
    private static final GroupDetails ECO_201_DETAILS =
            details(ECO_201, List.of(), List.of());

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private GroupService groupService;

    // List

    @ParameterizedTest
    @ValueSource(strings = {"OWNER", "ADMIN", "STAFF", "TEACHER", "STUDENT"})
    void list_shouldReturnListViewWithGroups_whenUserHasAnyRole(String role) throws Exception {

        when(groupService.findAllRows()).thenReturn(List.of(ECO_201, FIT_107));

        mockMvc.perform(get(LIST_URL).with(loggedIn(role)))
                .andExpect(status().isOk())
                .andExpect(view().name(GroupController.LIST_VIEW))
                .andExpect(model().attribute(GroupController.GROUPS_ATTRIBUTE, List.of(ECO_201, FIT_107)));

    }

    /** A group is shown as "short faculty name-group name", a group without students with 0. */
    @Test
    void list_shouldShowGroupsWithFacultyShortName_whenGroupsExist() throws Exception {

        when(groupService.findAllRows()).thenReturn(List.of(ECO_201, FIT_107));

        mockMvc.perform(get(LIST_URL).with(loggedIn(STUDENT)))
                .andExpect(content().string(containsString(displayName(ECO_201))))
                .andExpect(content().string(containsString(displayName(FIT_107))))
                .andExpect(content().string(containsString(FIT_107.facultyName())));

    }

    @Test
    void list_shouldShowEmptyMessage_whenThereAreNoGroups() throws Exception {

        when(groupService.findAllRows()).thenReturn(List.of());

        mockMvc.perform(get(LIST_URL).with(loggedIn(STUDENT)))
                .andExpect(status().isOk())
                .andExpect(model().attribute(GroupController.GROUPS_ATTRIBUTE, List.of()))
                .andExpect(content().string(containsString("There are no groups yet.")));

    }

    @Test
    void list_shouldLinkEveryGroupToItsPage_whenGroupsExist() throws Exception {

        when(groupService.findAllRows()).thenReturn(List.of(FIT_107));

        mockMvc.perform(get(LIST_URL).with(loggedIn(STUDENT)))
                .andExpect(content().string(containsString("href=\"" + detailsUrl(FIT_107) + "\"")));

    }

    @Test
    void list_shouldRedirectToLogin_whenUserIsAnonymous() throws Exception {

        mockMvc.perform(get(LIST_URL))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl(LOGIN_URL));

        verifyNoInteractions(groupService);

    }

    // Group page

    @ParameterizedTest
    @ValueSource(strings = {"OWNER", "ADMIN", "STAFF", "TEACHER", "STUDENT"})
    void details_shouldReturnDetailsViewWithGroup_whenUserHasAnyRole(String role) throws Exception {

        when(groupService.findDetails(FIT_107.id())).thenReturn(FIT_107_DETAILS);

        mockMvc.perform(get(detailsUrl(FIT_107)).with(loggedIn(role)))
                .andExpect(status().isOk())
                .andExpect(view().name(GroupController.DETAILS_VIEW))
                .andExpect(model().attribute(GroupController.GROUP_ATTRIBUTE, FIT_107_DETAILS));

    }

    /** Deactivated students stay in the group and are marked; the subjects come from the lessons of the group. */
    @Test
    void details_shouldShowStudentsWithStatusAndSubjects_whenGroupHasStudentsAndLessons() throws Exception {

        when(groupService.findDetails(FIT_107.id())).thenReturn(FIT_107_DETAILS);

        mockMvc.perform(get(detailsUrl(FIT_107)).with(loggedIn(STUDENT)))
                .andExpect(content().string(containsString(displayName(FIT_107))))
                .andExpect(content().string(containsString(FIT_107.facultyName())))
                .andExpect(content().string(containsString("Students: 2")))
                .andExpect(content().string(containsString(fullName(ACTIVE_STUDENT))))
                .andExpect(content().string(containsString(fullName(INACTIVE_STUDENT))))
                .andExpect(content().string(containsString("Inactive")))
                .andExpect(content().string(containsString(DATABASES.code())))
                .andExpect(content().string(containsString(DATABASES.departmentName())));

    }

    @Test
    void details_shouldShowEmptyMessages_whenGroupHasNoStudentsAndNoLessons() throws Exception {

        when(groupService.findDetails(ECO_201.id())).thenReturn(ECO_201_DETAILS);

        mockMvc.perform(get(detailsUrl(ECO_201)).with(loggedIn(STUDENT)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Students: 0")))
                .andExpect(content().string(containsString("There are no students in this group yet.")))
                .andExpect(content().string(containsString("No subjects yet.")));

    }

    @Test
    void details_shouldReturnNotFound_whenGroupDoesNotExist() throws Exception {

        when(groupService.findDetails(FIT_107.id()))
                .thenThrow(new EntityNotFoundException("Group %d not found".formatted(FIT_107.id())));

        mockMvc.perform(get(detailsUrl(FIT_107)).with(loggedIn(STUDENT)))
                .andExpect(status().isNotFound());

    }

    @Test
    void details_shouldRedirectToLogin_whenUserIsAnonymous() throws Exception {

        mockMvc.perform(get(detailsUrl(FIT_107)))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl(LOGIN_URL));

        verifyNoInteractions(groupService);

    }

    private static RequestPostProcessor loggedIn(String role) {
        return user(USERNAME).roles(role);
    }

    private static String detailsUrl(GroupRow group) {
        return LIST_URL + "/" + group.id();
    }

    /**
     * The group as the pages show it: "short faculty name-group name". Built here by hand, not with
     * GroupRow.displayName(), so the test does not check the code with the same code.
     */
    private static String displayName(GroupRow group) {
        return group.facultyShortName() + "-" + group.name();
    }

    private static GroupDetails details(GroupRow group, List<StudentRow> students, List<SubjectRow> subjects) {
        return new GroupDetails(group.id(), group.facultyShortName(), group.name(), group.facultyName(), students,
                subjects);
    }

    /** The name of a student as the group page shows it: last name, then first name. */
    private static String fullName(StudentRow student) {
        return student.lastName() + " " + student.firstName();
    }

}
