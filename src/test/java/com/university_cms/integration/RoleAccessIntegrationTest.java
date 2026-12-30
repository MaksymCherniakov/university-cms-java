package com.university_cms.integration;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Every role opens every page with real data: the status is the one of SPEC section 2, and the pages are rendered
 * without errors (a template or a lazy loading problem shows up here as 500).
 */
class RoleAccessIntegrationTest extends IntegrationTestBase {

    private static final String ANONYMOUS = "ANONYMOUS";

    static Stream<Arguments> pages() {

        List<Arguments> cases = new ArrayList<>();

        cases.addAll(expect(ANONYMOUS, 200, "/", "/courses", "/login", "/register"));
        cases.addAll(expect(ANONYMOUS, 302, "/subjects", "/groups", "/teachers", "/password", "/faculties",
                "/students", "/lessons", "/my-schedule", "/my-courses", "/admin/users"));

        cases.addAll(expect("STUDENT", 200, "/", "/subjects", "/groups", "/teachers", "/password", "/my-schedule"));
        cases.addAll(expect("STUDENT", 403, "/faculties", "/departments", "/rooms", "/time-slots", "/students",
                "/lessons", "/my-courses", "/admin/users"));

        cases.addAll(expect("TEACHER", 200, "/", "/subjects", "/groups", "/teachers", "/password", "/my-schedule",
                "/my-courses"));
        cases.addAll(expect("TEACHER", 403, "/faculties", "/departments", "/rooms", "/time-slots", "/students",
                "/lessons", "/admin/users"));

        cases.addAll(expect("STAFF", 200, "/", "/subjects", "/groups", "/teachers", "/password", "/faculties",
                "/departments", "/rooms", "/time-slots", "/students", "/lessons"));
        cases.addAll(expect("STAFF", 403, "/my-schedule", "/my-courses", "/admin/users"));

        for (String role : List.of("ADMIN", "OWNER")) {
            cases.addAll(expect(role, 200, "/", "/subjects", "/groups", "/teachers", "/password", "/faculties",
                    "/departments", "/rooms", "/time-slots", "/students", "/lessons", "/admin/users"));
            cases.addAll(expect(role, 403, "/my-schedule", "/my-courses"));
        }

        return cases.stream();

    }

    static Stream<Arguments> menus() {

        List<String> staffLinks = List.of("/faculties", "/departments", "/subjects", "/groups", "/rooms",
                "/time-slots", "/teachers", "/students", "/lessons");

        return Stream.of(
                Arguments.of("STUDENT", List.of("/subjects", "/groups", "/teachers", "/my-schedule"),
                        List.of("/faculties", "/departments", "/rooms", "/time-slots", "/students", "/lessons",
                                "/my-courses", "/admin/users")),
                Arguments.of("TEACHER", List.of("/subjects", "/groups", "/teachers", "/my-schedule", "/my-courses"),
                        List.of("/faculties", "/departments", "/rooms", "/time-slots", "/students", "/lessons",
                                "/admin/users")),
                Arguments.of("STAFF", staffLinks, List.of("/my-schedule", "/my-courses", "/admin/users")),
                Arguments.of("ADMIN", withUsers(staffLinks), List.of("/my-schedule", "/my-courses")),
                Arguments.of("OWNER", withUsers(staffLinks), List.of("/my-schedule", "/my-courses")));

    }

    @ParameterizedTest
    @MethodSource("pages")
    void page_shouldReturnStatusOfRole_whenRoleOpensPage(String role, String url, int expectedStatus)
            throws Exception {

        mockMvc.perform(getAs(role, url))
                .andExpect(status().is(expectedStatus));

    }

    @Test
    void page_shouldRedirectToLogin_whenAnonymousOpensPageThatIsNotPublic() throws Exception {

        mockMvc.perform(get("/subjects"))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl("/login"));

    }

    @ParameterizedTest
    @ValueSource(strings = {"STUDENT", "TEACHER", "STAFF", "ADMIN", "OWNER"})
    void courses_shouldRedirectToSubjects_whenLoggedInUserOpensPublicCourses(String role) throws Exception {

        mockMvc.perform(getAs(role, "/courses"))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl("/subjects"));

    }

    @ParameterizedTest
    @ValueSource(strings = {"STUDENT", "TEACHER", "STAFF", "ADMIN", "OWNER"})
    void register_shouldRedirectToHome_whenLoggedInUserOpensRegistration(String role) throws Exception {

        mockMvc.perform(getAs(role, "/register"))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl("/"));

    }

    @Test
    void courses_shouldShowCourseWithoutLinks_whenAnonymousOpensPublicCourses() throws Exception {

        mockMvc.perform(get("/courses"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(subject.getName())))
                .andExpect(content().string(containsString(department.getName())))
                .andExpect(content().string(not(containsString("href=\"/subjects"))))
                .andExpect(content().string(not(containsString("href=\"/students"))));

    }

    @ParameterizedTest
    @MethodSource("menus")
    void home_shouldShowOnlyMenuLinksOfRole_whenRoleOpensHomePage(String role, List<String> shownLinks,
                                                                 List<String> hiddenLinks) throws Exception {

        String page = mockMvc.perform(getAs(role, "/"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        for (String link : shownLinks) {
            assertThat(page).contains("href=\"" + link + "\"");
        }

        for (String link : hiddenLinks) {
            assertThat(page).doesNotContain("href=\"" + link + "\"");
        }

    }

    @Test
    void home_shouldShowGroupOfStudent_whenStudentIsInGroup() throws Exception {

        mockMvc.perform(getAs("STUDENT", "/"))
                .andExpect(content().string(containsString("Your group:")))
                .andExpect(content().string(containsString(faculty.getShortName() + "-" + group.getName())));

    }

    @ParameterizedTest
    @ValueSource(strings = {"STUDENT", "TEACHER", "STAFF", "ADMIN", "OWNER"})
    void groupAndTeacherPages_shouldShowRecords_whenLoggedInUserOpensThem(String role) throws Exception {

        mockMvc.perform(get("/groups/{id}", group.getId()).session(session(role)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(studentUser.getLastName())));

        mockMvc.perform(get("/teachers/{id}", teacher.getId()).session(session(role)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(teacherUser.getLastName())));

    }

    @ParameterizedTest
    @ValueSource(strings = {"STUDENT", "STAFF", "ADMIN"})
    void recordPage_shouldReturnNotFound_whenRecordDoesNotExist(String role) throws Exception {

        mockMvc.perform(get("/groups/{id}", Long.MAX_VALUE).session(session(role)))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/teachers/{id}", Long.MAX_VALUE).session(session(role)))
                .andExpect(status().isNotFound());

    }

    @ParameterizedTest
    @ValueSource(strings = {"STUDENT", "TEACHER"})
    void mySchedule_shouldShowLessonOfGroup_whenStudentOrTeacherOpensDayOfLesson(String role) throws Exception {

        mockMvc.perform(get("/my-schedule").param("date", futureLesson.getDate().toString())
                        .session(session(role)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(subject.getName())));

    }

    @Test
    void mySchedule_shouldShowNoLesson_whenStudentOpensDayWithoutLessons() throws Exception {

        LocalDate emptyDay = futureLesson.getDate().plusDays(1);

        mockMvc.perform(get("/my-schedule").param("date", emptyDay.toString()).session(session("STUDENT")))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString(subject.getName()))));

    }

    @Test
    void myCourses_shouldBeEmptyList_whenTeacherHasNoCourses() throws Exception {

        mockMvc.perform(get("/my-courses").session(session("TEACHER")))
                .andExpect(status().isOk());

    }

    @Test
    void lessons_shouldShowLesson_whenStaffOpensDayOfLesson() throws Exception {

        mockMvc.perform(get("/lessons").param("date", futureLesson.getDate().toString()).session(session("STAFF")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(subject.getName())))
                .andExpect(content().string(containsString(teacherUser.getLastName())));

    }

    @Test
    void adminUsers_shouldListUsersWithActions_whenAdminOpensPage() throws Exception {

        mockMvc.perform(get("/admin/users").session(session("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(studentUser.getEmail())))
                .andExpect(content().string(containsString("/admin/users/" + studentUser.getId() + "/deactivate")))
                .andExpect(content().string(not(containsString(
                        "/admin/users/" + adminUser.getId() + "/deactivate"))));

    }

    private MockHttpServletRequestBuilder getAs(String role, String url) throws Exception {

        MockHttpServletRequestBuilder request = get(url);
        MockHttpSession session = session(role);

        if (session != null) {
            request.session(session);
        }

        return request;

    }

    private MockHttpSession session(String role) throws Exception {
        return switch (role) {
            case ANONYMOUS -> null;
            case "STUDENT" -> login(studentUser);
            case "TEACHER" -> login(teacherUser);
            case "STAFF"   -> login(staffUser);
            case "ADMIN"   -> login(adminUser);
            case "OWNER"   -> login(ownerUser);
            default        -> throw new IllegalArgumentException("Unknown role " + role);
        };
    }

    private static List<Arguments> expect(String role, int expectedStatus, String... urls) {

        List<Arguments> cases = new ArrayList<>();

        for (String url : urls) {
            cases.add(Arguments.of(role, url, expectedStatus));
        }

        return cases;

    }

    private static List<String> withUsers(List<String> links) {

        List<String> all = new ArrayList<>(links);
        all.add("/admin/users");

        return all;

    }

}
