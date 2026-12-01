package com.university_cms.config;

import jakarta.servlet.RequestDispatcher;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static com.university_cms.security.TestCurrentUsers.currentUser;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Checks the page templates/error/403.html (SPEC US-9). It needs the whole application, because the choice of the page
 * for the status 403 is done by the error handling of Spring Boot, which is not in a @WebMvcTest slice.
 */
@SpringBootTest
@AutoConfigureMockMvc
class AccessDeniedPageTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void errorPage_shouldShowAccessDeniedPage_whenStatusIsForbidden() throws Exception {

        mockMvc.perform(get("/error")
                        .with(user(currentUser("student@university.example", "STUDENT")))
                        .accept(MediaType.TEXT_HTML)
                        .requestAttr(RequestDispatcher.ERROR_STATUS_CODE, 403))
                .andExpect(status().isForbidden())
                .andExpect(content().string(containsString("You do not have rights to open this page.")))
                .andExpect(content().string(containsString("Go to the home page")));

    }

}
