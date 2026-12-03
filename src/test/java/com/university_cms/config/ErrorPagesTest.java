package com.university_cms.config;

import jakarta.servlet.RequestDispatcher;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import static com.university_cms.security.TestCurrentUsers.currentUser;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Checks the pages templates/error/404.html, 500.html and 4xx.html. They need the whole application, because the
 * choice of the page for a status is done by the error handling of Spring Boot, which is not in a @WebMvcTest slice.
 */
@SpringBootTest
@AutoConfigureMockMvc
class ErrorPagesTest {

    private static final String HOME_LINK_TEXT = "Go to the home page";

    private static final String HIDDEN_DETAIL = "Group 999 not found";

    @Autowired
    private MockMvc mockMvc;

    @Test
    void errorPage_shouldShowNotFoundPageWithMenu_whenStatusIsNotFound() throws Exception {

        mockMvc.perform(errorRequest(404).with(user(currentUser("student@university.example", "STUDENT"))))
                .andExpect(status().isNotFound())
                .andExpect(content().string(containsString("Page not found")))
                .andExpect(content().string(containsString(HOME_LINK_TEXT)))
                .andExpect(content().string(containsString("navbar")));

    }

    @Test
    void errorPage_shouldNotShowTextOfException_whenStatusIsNotFound() throws Exception {

        mockMvc.perform(errorRequest(404).requestAttr(RequestDispatcher.ERROR_MESSAGE, HIDDEN_DETAIL)
                        .with(user(currentUser("student@university.example", "STUDENT"))))
                .andExpect(content().string(not(containsString(HIDDEN_DETAIL))));

    }

    @Test
    void errorPage_shouldShowServerErrorPageWithoutDetails_whenStatusIsServerError() throws Exception {

        mockMvc.perform(errorRequest(500)
                        .requestAttr(RequestDispatcher.ERROR_MESSAGE, HIDDEN_DETAIL)
                        .requestAttr(RequestDispatcher.ERROR_EXCEPTION, new IllegalStateException(HIDDEN_DETAIL))
                        .with(user(currentUser("student@university.example", "STUDENT"))))
                .andExpect(status().isInternalServerError())
                .andExpect(content().string(containsString("Something went wrong")))
                .andExpect(content().string(containsString(HOME_LINK_TEXT)))
                .andExpect(content().string(not(containsString(HIDDEN_DETAIL))))
                .andExpect(content().string(not(containsString("IllegalStateException"))));

    }

    @Test
    void errorPage_shouldShowServerErrorPage_whenUserIsAnonymous() throws Exception {

        mockMvc.perform(errorRequest(500))
                .andExpect(status().isInternalServerError())
                .andExpect(content().string(containsString("Something went wrong")));

    }

    @Test
    void errorPage_shouldShowGenericPageWithStatus_whenStatusIsBadRequest() throws Exception {

        mockMvc.perform(errorRequest(400).with(user(currentUser("student@university.example", "STUDENT"))))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(containsString("The request cannot be processed")))
                .andExpect(content().string(containsString("Status: 400")));

    }

    private static MockHttpServletRequestBuilder errorRequest(int statusCode) {
        return get("/error")
                .accept(MediaType.TEXT_HTML)
                .requestAttr(RequestDispatcher.ERROR_STATUS_CODE, statusCode);
    }

}
