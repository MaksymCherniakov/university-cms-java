package com.university_cms.controller;

import com.university_cms.config.SecurityConfig;
import com.university_cms.controller.enums.MenuSection;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@WebMvcTest(HomeController.class)
@Import(SecurityConfig.class)
class HomeControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    @WithMockUser(roles = "ADMIN")
    void home_shouldReturnIndexViewWithMenuGroups_whenRootPageIsRequested() throws Exception {

        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(view().name(HomeController.HOME_VIEW))
                .andExpect(model().attribute(MenuAdvice.MENU_GROUPS_ATTRIBUTE, MenuSection.byGroup()));

    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void home_shouldRenderEveryMenuGroupAsDropdown_whenNavbarIsRendered() throws Exception {

        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Reference data")))
                .andExpect(content().string(containsString("People")))
                .andExpect(content().string(containsString("Schedule")))
                .andExpect(content().string(containsString("class=\"nav-item dropdown\"")));

    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void home_shouldRenderLinkToEverySection_whenPageIsOpened() throws Exception {

        var result = mockMvc.perform(get("/"))
                .andExpect(status().isOk());

        for (MenuSection section : MenuSection.values()) {
            result.andExpect(content().string(containsString("href=\"" + section.getPath() + "\"")));
        }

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
    @WithMockUser(roles = "STUDENT")
    void home_shouldShowOnlyLessonsAndSubjects_whenUserIsStudent() throws Exception {

        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("href=\"/lessons\"")))
                .andExpect(content().string(containsString("href=\"/subjects\"")))
                .andExpect(content().string(not(containsString("href=\"/faculties\""))))
                .andExpect(content().string(not(containsString("href=\"/teachers\""))));

    }

    @Test
    @WithMockUser(username = "staff@university.example", roles = "STAFF")
    void home_shouldShowEmailRoleAndLogoutButton_whenUserIsLoggedIn() throws Exception {

        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("staff@university.example")))
                .andExpect(content().string(containsString("(Staff)")))
                .andExpect(content().string(containsString("action=\"/logout\"")));

    }

    /** After a form login Spring Security 7 adds the authority FACTOR_PASSWORD, which is not a role. */
    @Test
    void home_shouldShowOnlyRoles_whenUserAlsoHasFactorAuthority() throws Exception {

        mockMvc.perform(get("/").with(user("staff@university.example")
                        .authorities(new SimpleGrantedAuthority("ROLE_STAFF"),
                                new SimpleGrantedAuthority("FACTOR_PASSWORD"))))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("(Staff)")))
                .andExpect(content().string(not(containsString("role.null"))));

    }

}
