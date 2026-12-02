package com.university_cms.config;

import com.university_cms.controller.university.SubjectController;
import com.university_cms.controller.user.PasswordController;
import com.university_cms.service.university.DepartmentService;
import com.university_cms.service.university.SubjectService;
import com.university_cms.service.user.CurrentUser;
import com.university_cms.service.user.PasswordService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest({SubjectController.class, PasswordController.class})
@Import(SecurityConfig.class)
class PasswordChangeRequiredFilterTest {

    private static final String PASSWORD_URL = "/password";

    private final CurrentUser userWithOneTimePassword = new CurrentUser(1L, "one-time", "hash",
            AuthorityUtils.createAuthorityList("ROLE_STUDENT"), true, true);

    private final CurrentUser userWithOwnPassword = new CurrentUser(2L, "own", "hash",
            AuthorityUtils.createAuthorityList("ROLE_STUDENT"), true, false);

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private SubjectService subjectService;

    @MockitoBean
    private DepartmentService departmentService;

    @MockitoBean
    private PasswordService passwordService;

    @ParameterizedTest
    @ValueSource(strings = {"/", "/subjects", "/groups", "/my-schedule"})
    void page_shouldRedirectToPasswordPage_whenUserHasOnlyOneTimePassword(String path) throws Exception {

        mockMvc.perform(get(path).with(user(userWithOneTimePassword)))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl(PASSWORD_URL));

    }

    @Test
    void post_shouldRedirectToPasswordPage_whenUserHasOnlyOneTimePassword() throws Exception {

        mockMvc.perform(post("/subjects").with(user(userWithOneTimePassword)).with(csrf()))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl(PASSWORD_URL));

    }

    @Test
    void passwordPage_shouldBeAvailable_whenUserHasOnlyOneTimePassword() throws Exception {

        mockMvc.perform(get(PASSWORD_URL).with(user(userWithOneTimePassword)))
                .andExpect(status().isOk());

    }

    @Test
    void staticFiles_shouldBeAvailable_whenUserHasOnlyOneTimePassword() throws Exception {

        mockMvc.perform(get("/css/app.css").with(user(userWithOneTimePassword)))
                .andExpect(status().isOk());

    }

    @Test
    void logout_shouldWork_whenUserHasOnlyOneTimePassword() throws Exception {

        mockMvc.perform(post("/logout").with(user(userWithOneTimePassword)).with(csrf()))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl("/login?logout"));

    }

    @Test
    void subjects_shouldBeAvailable_whenUserHasOwnPassword() throws Exception {

        mockMvc.perform(get("/subjects").with(user(userWithOwnPassword)))
                .andExpect(status().isOk());

    }

}
