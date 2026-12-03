package com.university_cms.controller.user;

import com.university_cms.dto.form.user.ChangePasswordForm;
import com.university_cms.exception.user.PasswordNotChangedException;
import com.university_cms.exception.user.WrongPasswordException;
import com.university_cms.service.user.CurrentUser;
import com.university_cms.service.user.PasswordService;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class PasswordController {

    public static final String PASSWORD_VIEW                    = "password";
    public static final String FORM_ATTRIBUTE                   = "changePasswordForm";
    public static final String PASSWORD_CHANGE_REQUIRED_ATTRIBUTE = "passwordChangeRequired";
    public static final String SUCCESS_ATTRIBUTE                = "successMessageKey";
    public static final String PASSWORD_CHANGED_MESSAGE         = "password.changed";

    public static final String WRONG_PASSWORD_ERROR_CODE = "password.current.wrong";
    public static final String SAME_PASSWORD_ERROR_CODE  = "password.new.same";

    private static final String CURRENT_PASSWORD_FIELD = "currentPassword";
    private static final String NEW_PASSWORD_FIELD     = "newPassword";
    private static final String REDIRECT_TO_HOME       = "redirect:/";

    private final PasswordService passwordService;

    public PasswordController(PasswordService passwordService) {
        this.passwordService = passwordService;
    }

    @GetMapping("/password")
    public String form(@AuthenticationPrincipal CurrentUser currentUser, Model model) {

        model.addAttribute(FORM_ATTRIBUTE, new ChangePasswordForm());

        return passwordView(currentUser, model);

    }

    @PostMapping("/password")
    public String change(@AuthenticationPrincipal CurrentUser currentUser,
                         @Valid @ModelAttribute(FORM_ATTRIBUTE) ChangePasswordForm form,
                         BindingResult bindingResult,
                         HttpSession session,
                         Model model,
                         RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors()) {
            return passwordView(currentUser, model);
        }

        try {
            passwordService.change(currentUser, session.getId(), form);
        } catch (WrongPasswordException _) {
            bindingResult.rejectValue(CURRENT_PASSWORD_FIELD, WRONG_PASSWORD_ERROR_CODE);
            return passwordView(currentUser, model);
        } catch (PasswordNotChangedException _) {
            bindingResult.rejectValue(NEW_PASSWORD_FIELD, SAME_PASSWORD_ERROR_CODE);
            return passwordView(currentUser, model);
        }

        redirectAttributes.addFlashAttribute(SUCCESS_ATTRIBUTE, PASSWORD_CHANGED_MESSAGE);

        return REDIRECT_TO_HOME;

    }

    private static String passwordView(CurrentUser currentUser, Model model) {

        model.addAttribute(PASSWORD_CHANGE_REQUIRED_ATTRIBUTE, currentUser.isPasswordChangeRequired());

        return PASSWORD_VIEW;

    }

}
