package com.university_cms.controller.user;

import com.university_cms.config.SecurityConfig;
import com.university_cms.dto.form.user.ChangePasswordForm;
import com.university_cms.exception.user.PasswordNotChangedException;
import com.university_cms.exception.user.WrongPasswordException;
import com.university_cms.service.user.CurrentUser;
import com.university_cms.service.user.PasswordService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@WebMvcTest(PasswordController.class)
@Import(SecurityConfig.class)
class PasswordControllerTest {

    private static final String PASSWORD_URL = "/password";
    private static final String HOME_URL     = "/";
    private static final String LOGIN_URL    = "/login";

    private final ChangePasswordForm changePasswordForm = changePasswordForm("OneTime123", "MyOwn123");

    private final CurrentUser currentUser = new CurrentUser(1L, "test", "hash", AuthorityUtils.createAuthorityList("ROLE_STUDENT"), true, true);

    private final MockHttpSession session = new MockHttpSession();

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PasswordService passwordService;

    @Test
    void form_shouldReturnPasswordViewWithRequiredFlag_whenUserHasOneTimePassword() throws Exception {

        mockMvc.perform(get(PASSWORD_URL).with(user(currentUser)))
                .andExpect(status().isOk())
                .andExpect(view().name(PasswordController.PASSWORD_VIEW))
                .andExpect(model().attribute(PasswordController.PASSWORD_CHANGE_REQUIRED_ATTRIBUTE, true));

    }

    @Test
    void form_shouldRedirectToLogin_whenUserIsAnonymous() throws Exception {

        mockMvc.perform(get(PASSWORD_URL))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl(LOGIN_URL));

    }

    @Test
    void change_shouldChangePasswordAndRedirectToHome_whenFormIsValid() throws Exception {

        mockMvc.perform(validChange())
                .andExpect(status().isFound())
                .andExpect(redirectedUrl(HOME_URL))
                .andExpect(flash().attribute(PasswordController.SUCCESS_ATTRIBUTE,
                        PasswordController.PASSWORD_CHANGED_MESSAGE));

        ArgumentCaptor<ChangePasswordForm> form = ArgumentCaptor.forClass(ChangePasswordForm.class);
        verify(passwordService).change(eq(currentUser), eq(session.getId()), form.capture());
        assertThat(form.getValue().getCurrentPassword()).isEqualTo(changePasswordForm.getCurrentPassword());
        assertThat(form.getValue().getNewPassword()).isEqualTo(changePasswordForm.getNewPassword());

    }

    @ParameterizedTest
    @CsvSource({
            "Short1,      Short1,      newPassword",
            "lettersonly, lettersonly, newPassword",
            "12345678,    12345678,    newPassword",
            "MyOwn123,    MyOwn124,    newPasswordRepeated"
    })
    void change_shouldShowErrorNearFieldAndChangeNothing_whenNewPasswordIsWrong(String newPassword,
                                                                              String newPasswordRepeat,
                                                                              String errorField) throws Exception {

        mockMvc.perform(change(Map.of("newPassword", newPassword, "newPasswordRepeat", newPasswordRepeat)))
                .andExpect(status().isOk())
                .andExpect(view().name(PasswordController.PASSWORD_VIEW))
                .andExpect(model().attributeHasFieldErrors(PasswordController.FORM_ATTRIBUTE, errorField));

        verifyNoInteractions(passwordService);

    }

    @Test
    void change_shouldShowErrorNearCurrentPassword_whenCurrentPasswordIsEmpty() throws Exception {

        mockMvc.perform(change(Map.of("currentPassword", "")))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors(PasswordController.FORM_ATTRIBUTE, "currentPassword"));

        verifyNoInteractions(passwordService);

    }

    @Test
    void change_shouldShowErrorNearCurrentPassword_whenCurrentPasswordIsWrong() throws Exception {

        doThrow(new WrongPasswordException(currentUser.getId())).when(passwordService)
                .change(any(CurrentUser.class), any(String.class), any(ChangePasswordForm.class));

        mockMvc.perform(validChange())
                .andExpect(status().isOk())
                .andExpect(view().name(PasswordController.PASSWORD_VIEW))
                .andExpect(model().attributeHasFieldErrorCode(PasswordController.FORM_ATTRIBUTE, "currentPassword",
                        PasswordController.WRONG_PASSWORD_ERROR_CODE));

    }

    @Test
    void change_shouldShowErrorNearNewPassword_whenNewPasswordEqualsCurrentOne() throws Exception {

        doThrow(new PasswordNotChangedException(currentUser.getId())).when(passwordService)
                .change(any(CurrentUser.class), any(String.class), any(ChangePasswordForm.class));

        mockMvc.perform(validChange())
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrorCode(PasswordController.FORM_ATTRIBUTE, "newPassword",
                        PasswordController.SAME_PASSWORD_ERROR_CODE));

    }

    @Test
    void change_shouldReturnForbidden_whenCsrfTokenIsMissing() throws Exception {

        mockMvc.perform(post(PASSWORD_URL).with(user(currentUser)).session(session)
                        .param("currentPassword", changePasswordForm.getCurrentPassword())
                        .param("newPassword", changePasswordForm.getNewPassword())
                        .param("newPasswordRepeat", changePasswordForm.getNewPasswordRepeat()))
                .andExpect(status().isForbidden());

        verifyNoInteractions(passwordService);

    }

    private static ChangePasswordForm changePasswordForm(String currentPassword, String newPassword) {

        ChangePasswordForm form = new ChangePasswordForm();
        form.setCurrentPassword(currentPassword);
        form.setNewPassword(newPassword);
        form.setNewPasswordRepeat(newPassword);

        return form;

    }

    private MockHttpServletRequestBuilder validChange() {
        return change(Map.of());
    }

    private MockHttpServletRequestBuilder change(Map<String, String> changedFields) {

        Map<String, String> fields = new HashMap<>(Map.of(
                "currentPassword", changePasswordForm.getCurrentPassword(),
                "newPassword", changePasswordForm.getNewPassword(),
                "newPasswordRepeat", changePasswordForm.getNewPasswordRepeat()));
        fields.putAll(changedFields);

        MockHttpServletRequestBuilder request = post(PASSWORD_URL).with(user(currentUser)).with(csrf()).session(session);
        fields.forEach(request::param);

        return request;

    }

}
