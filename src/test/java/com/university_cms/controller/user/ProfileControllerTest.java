package com.university_cms.controller.user;

import com.university_cms.config.SecurityConfig;
import com.university_cms.dto.view.user.UserProfile;
import com.university_cms.model.enums.RoleName;
import com.university_cms.service.user.CurrentUser;
import com.university_cms.service.user.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@WebMvcTest(ProfileController.class)
@Import(SecurityConfig.class)
class ProfileControllerTest {

    private static final String PROFILE_URL = "/profile";
    private static final String LOGIN_URL   = "/login";

    private final CurrentUser currentUser = new CurrentUser(7L, "olena.shevchenko@university.example", "hash",
            AuthorityUtils.createAuthorityList("ROLE_STAFF", "ROLE_TEACHER", "FACTOR_PASSWORD"), true);

    private final UserProfile profile = new UserProfile("Olena Shevchenko", currentUser.getUsername(),
            List.of(RoleName.STAFF, RoleName.TEACHER));

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserService userService;

    @Test
    void profile_shouldShowFullNameEmailRolesAndLinkToPasswordPage_whenUserIsLoggedIn() throws Exception {

        when(userService.findProfile(currentUser.getId())).thenReturn(profile);

        mockMvc.perform(get(PROFILE_URL).with(user(currentUser)))
                .andExpect(status().isOk())
                .andExpect(view().name(ProfileController.PROFILE_VIEW))
                .andExpect(model().attribute(ProfileController.PROFILE_ATTRIBUTE, profile))
                .andExpect(content().string(containsString(profile.fullName())))
                .andExpect(content().string(containsString(profile.email())))
                .andExpect(content().string(containsString("Staff, Teacher")))
                .andExpect(content().string(containsString("href=\"/password\"")))
                .andExpect(content().string(not(containsString("role.null"))));

    }

    @Test
    void profile_shouldRedirectToLogin_whenUserIsAnonymous() throws Exception {

        mockMvc.perform(get(PROFILE_URL))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl(LOGIN_URL));

        verifyNoInteractions(userService);

    }

}
