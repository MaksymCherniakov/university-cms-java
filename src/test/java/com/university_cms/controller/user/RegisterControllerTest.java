package com.university_cms.controller.user;

import com.university_cms.config.SecurityConfig;
import com.university_cms.dto.form.user.RegistrationForm;
import com.university_cms.exception.user.EmailTakenException;
import com.university_cms.service.university.StudentService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.HashMap;
import java.util.Map;

import static com.university_cms.security.TestCurrentUsers.currentUser;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@WebMvcTest(RegisterController.class)
@Import(SecurityConfig.class)
class RegisterControllerTest {

    private static final String REGISTER_URL = "/register";
    private static final String HOME_URL     = "/";
    private static final String LOGIN_URL    = "/login?registered";

    private final RegistrationForm registrationForm = registrationForm("Secret123");

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private StudentService studentService;

    @Test
    void form_shouldReturnRegisterView_whenUserIsAnonymous() throws Exception {

        mockMvc.perform(get(REGISTER_URL))
                .andExpect(status().isOk())
                .andExpect(view().name(RegisterController.REGISTER_VIEW))
                .andExpect(model().attributeExists(RegisterController.FORM_ATTRIBUTE));

    }

    @Test
    void form_shouldRedirectToHome_whenUserIsLoggedIn() throws Exception {

        mockMvc.perform(get(REGISTER_URL).with(user(currentUser("test", "STUDENT"))))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl(HOME_URL));

    }

    @Test
    void register_shouldRegisterStudentAndRedirectToLogin_whenFormIsValid() throws Exception {

        mockMvc.perform(validRegistration())
                .andExpect(status().isFound())
                .andExpect(redirectedUrl(LOGIN_URL));

        ArgumentCaptor<RegistrationForm> form = ArgumentCaptor.forClass(RegistrationForm.class);
        verify(studentService).register(form.capture());
        assertThat(form.getValue().getFirstName()).isEqualTo(registrationForm.getFirstName());
        assertThat(form.getValue().getLastName()).isEqualTo(registrationForm.getLastName());
        assertThat(form.getValue().getEmail()).isEqualTo(registrationForm.getEmail());
        assertThat(form.getValue().getPassword()).isEqualTo(registrationForm.getPassword());

    }

    @ParameterizedTest
    @CsvSource({
            "Short1,      Short1,      password",
            "lettersonly, lettersonly, password",
            "12345678,    12345678,    password",
            "Secret123,   Secret124,   passwordRepeated"
    })
    void register_shouldShowErrorNearPasswordAndSaveNothing_whenPasswordIsWrong(String password,
                                                                              String passwordRepeat,
                                                                              String errorField) throws Exception {

        mockMvc.perform(registration(Map.of("password", password, "passwordRepeat", passwordRepeat)))
                .andExpect(status().isOk())
                .andExpect(view().name(RegisterController.REGISTER_VIEW))
                .andExpect(model().attributeHasFieldErrors(RegisterController.FORM_ATTRIBUTE, errorField));

        verifyNoInteractions(studentService);

    }

    @ParameterizedTest
    @CsvSource({
            "email,     not-an-email",
            "email,     ''",
            "firstName, ' '",
            "lastName,  ''"
    })
    void register_shouldShowErrorNearFieldAndSaveNothing_whenFieldIsWrong(String field, String value)
            throws Exception {

        mockMvc.perform(registration(Map.of(field, value)))
                .andExpect(status().isOk())
                .andExpect(view().name(RegisterController.REGISTER_VIEW))
                .andExpect(model().attributeHasFieldErrors(RegisterController.FORM_ATTRIBUTE, field));

        verifyNoInteractions(studentService);

    }

    @Test
    void register_shouldShowErrorNearEmail_whenEmailIsTaken() throws Exception {

        doThrow(new EmailTakenException(registrationForm.getEmail(), null)).when(studentService).register(any(RegistrationForm.class));

        mockMvc.perform(validRegistration())
                .andExpect(status().isOk())
                .andExpect(view().name(RegisterController.REGISTER_VIEW))
                .andExpect(model().attributeHasFieldErrorCode(RegisterController.FORM_ATTRIBUTE, "email",
                        RegisterController.EMAIL_TAKEN_ERROR_CODE));

    }

    @Test
    void register_shouldRedirectToHomeAndSaveNothing_whenUserIsLoggedIn() throws Exception {

        mockMvc.perform(validRegistration().with(user(currentUser("test", "STUDENT"))))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl(HOME_URL));

        verify(studentService, never()).register(any(RegistrationForm.class));

    }

    @Test
    void register_shouldReturnForbidden_whenCsrfTokenIsMissing() throws Exception {

        mockMvc.perform(post(REGISTER_URL)
                        .param("firstName", registrationForm.getFirstName()).param("lastName", registrationForm.getLastName())
                        .param("email", registrationForm.getEmail())
                        .param("password", registrationForm.getPassword())
                        .param("passwordRepeat", registrationForm.getPasswordRepeat()))
                .andExpect(status().isForbidden());

        verifyNoInteractions(studentService);

    }

    private static RegistrationForm registrationForm(String password) {

        RegistrationForm form = new RegistrationForm();
        form.setFirstName("Maria");
        form.setLastName("Melnyk");
        form.setEmail("maria.melnyk@example.com");
        form.setPassword(password);
        form.setPasswordRepeat(password);

        return form;

    }

    private MockHttpServletRequestBuilder validRegistration() {
        return registration(Map.of());
    }

    private MockHttpServletRequestBuilder registration(Map<String, String> changedFields) {

        Map<String, String> fields = new HashMap<>(Map.of(
                "firstName", registrationForm.getFirstName(),
                "lastName", registrationForm.getLastName(),
                "email", registrationForm.getEmail(),
                "password", registrationForm.getPassword(),
                "passwordRepeat", registrationForm.getPasswordRepeat()));
        fields.putAll(changedFields);

        MockHttpServletRequestBuilder request = post(REGISTER_URL).with(csrf());
        fields.forEach(request::param);

        return request;

    }

}
