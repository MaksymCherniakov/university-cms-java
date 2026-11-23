package com.university_cms.controller.user;

import com.university_cms.config.SecurityConfig;
import com.university_cms.service.user.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

/** The list of users on the login page is shown only with the development profile, so the tests activate it. */
@WebMvcTest(LoginController.class)
@Import(SecurityConfig.class)
@ActiveProfiles("create-sample-data")
class LoginControllerTest {

    private static final List<String> EMAILS = List.of("ivan@university.example", "olha@university.example");

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserService userService;

    @Test
    void login_shouldReturnLoginViewWithUserEmails_whenUserIsAnonymous() throws Exception {

        when(userService.findAllEmails()).thenReturn(EMAILS);

        mockMvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(view().name(LoginController.LOGIN_VIEW))
                .andExpect(model().attribute(LoginController.USER_EMAILS_ATTRIBUTE, EMAILS));

    }

    @Test
    void login_shouldShowEveryEmailInTheDropdown_whenUsersExist() throws Exception {

        when(userService.findAllEmails()).thenReturn(EMAILS);

        mockMvc.perform(get("/login"))
                .andExpect(content().string(containsString("data-email=\"ivan@university.example\"")))
                .andExpect(content().string(containsString("data-email=\"olha@university.example\"")));

    }

    @Test
    void login_shouldShowErrorMessage_whenLoginFailed() throws Exception {

        mockMvc.perform(get("/login").param("error"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Wrong email or password")));

    }

}
