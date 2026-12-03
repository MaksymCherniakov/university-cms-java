package com.university_cms.controller.user;

import com.university_cms.dto.form.user.RegistrationForm;
import com.university_cms.exception.user.EmailTakenException;
import com.university_cms.service.university.StudentService;
import com.university_cms.service.user.CurrentUser;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;

@Controller
public class RegisterController {

    public static final String REGISTER_VIEW   = "register";
    public static final String FORM_ATTRIBUTE  = "registrationForm";

    public static final String EMAIL_TAKEN_ERROR_CODE = "registration.email.taken";

    private static final String EMAIL_FIELD          = "email";
    private static final String REDIRECT_TO_HOME     = "redirect:/";
    private static final String REDIRECT_TO_LOGIN    = "redirect:/login?registered";

    private final StudentService studentService;

    public RegisterController(StudentService studentService) {
        this.studentService = studentService;
    }

    @GetMapping("/register")
    public String form(@AuthenticationPrincipal CurrentUser currentUser, Model model) {

        if (currentUser != null) {
            return REDIRECT_TO_HOME;
        }

        model.addAttribute(FORM_ATTRIBUTE, new RegistrationForm());

        return REGISTER_VIEW;

    }

    @PostMapping("/register")
    public String register(@AuthenticationPrincipal CurrentUser currentUser,
                           @Valid @ModelAttribute(FORM_ATTRIBUTE) RegistrationForm form,
                           BindingResult bindingResult) {

        if (currentUser != null) {
            return REDIRECT_TO_HOME;
        }

        if (bindingResult.hasErrors()) {
            return REGISTER_VIEW;
        }

        try {
            studentService.register(form);
        } catch (EmailTakenException _) {
            bindingResult.rejectValue(EMAIL_FIELD, EMAIL_TAKEN_ERROR_CODE);
            return REGISTER_VIEW;
        }

        return REDIRECT_TO_LOGIN;

    }

}
