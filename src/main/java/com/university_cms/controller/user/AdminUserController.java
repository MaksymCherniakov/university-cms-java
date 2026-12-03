package com.university_cms.controller.user;

import com.university_cms.controller.enums.message.UserMessage;
import com.university_cms.dto.form.user.NewUserForm;
import com.university_cms.dto.form.user.UserDataForm;
import com.university_cms.exception.user.EmailTakenException;
import com.university_cms.exception.user.UserChangeNotAllowedException;
import com.university_cms.model.enums.RoleName;
import com.university_cms.service.user.CurrentUser;
import com.university_cms.service.user.UserService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Admin panel: the list of users, creating STAFF and ADMIN, changing data, deactivating and activating, resetting
 * passwords and adding and removing roles. Only ADMIN and OWNER open it, see SecurityConfig. The rules are checked by
 * UserService; the controller only shows the message of a refusal.
 */
@Controller
@RequestMapping("/admin/users")
public class AdminUserController {

    public static final String LIST_VIEW                  = "admin/users";
    public static final String FORM_VIEW                  = "admin/user-form";
    public static final String USERS_ATTRIBUTE            = "users";
    public static final String ASSIGNABLE_ROLES_ATTRIBUTE = "assignableRoles";
    public static final String CURRENT_USER_ID_ATTRIBUTE  = "currentUserId";
    public static final String FORM_ATTRIBUTE             = "form";
    public static final String USER_ID_ATTRIBUTE          = "userId";
    public static final String ERROR_ATTRIBUTE            = "errorMessageKey";
    public static final String SUCCESS_ATTRIBUTE          = "successMessageKey";

    public static final String EMAIL_TAKEN_ERROR_CODE = "admin.users.email.taken";

    private static final String REDIRECT_TO_LIST = "redirect:/admin/users";

    private final UserService userService;

    public AdminUserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    public String list(@AuthenticationPrincipal CurrentUser currentUser, Model model) {

        model.addAttribute(USERS_ATTRIBUTE, userService.findAllRows());
        model.addAttribute(ASSIGNABLE_ROLES_ATTRIBUTE, UserService.ASSIGNABLE_ROLES);
        model.addAttribute(CURRENT_USER_ID_ATTRIBUTE, currentUser.getId());

        return LIST_VIEW;

    }

    @GetMapping("/new")
    public String newForm(Model model) {

        model.addAttribute(FORM_ATTRIBUTE, new NewUserForm());
        model.addAttribute(ASSIGNABLE_ROLES_ATTRIBUTE, UserService.ASSIGNABLE_ROLES);

        return FORM_VIEW;

    }

    @PostMapping("/new")
    public String create(@Valid @ModelAttribute(FORM_ATTRIBUTE) NewUserForm form,
                         BindingResult bindingResult,
                         Model model,
                         RedirectAttributes redirectAttributes) {

        model.addAttribute(ASSIGNABLE_ROLES_ATTRIBUTE, UserService.ASSIGNABLE_ROLES);

        if (bindingResult.hasErrors()) {
            return FORM_VIEW;
        }

        try {
            userService.createStaffOrAdmin(form);
        } catch (EmailTakenException exception) {
            bindingResult.rejectValue("email", EMAIL_TAKEN_ERROR_CODE);
            return FORM_VIEW;
        }

        redirectAttributes.addFlashAttribute(SUCCESS_ATTRIBUTE, UserMessage.CREATED.getKey());

        return REDIRECT_TO_LIST;

    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Long id, Model model) {

        model.addAttribute(FORM_ATTRIBUTE, userService.findDataForm(id));
        model.addAttribute(USER_ID_ATTRIBUTE, id);

        return FORM_VIEW;

    }

    @PostMapping("/{id}/edit")
    public String update(@PathVariable Long id,
                         @Valid @ModelAttribute(FORM_ATTRIBUTE) UserDataForm form,
                         BindingResult bindingResult,
                         Model model,
                         RedirectAttributes redirectAttributes) {

        model.addAttribute(USER_ID_ATTRIBUTE, id);

        if (bindingResult.hasErrors()) {
            return FORM_VIEW;
        }

        try {
            userService.updateData(id, form);
        } catch (EmailTakenException exception) {
            bindingResult.rejectValue("email", EMAIL_TAKEN_ERROR_CODE);
            return FORM_VIEW;
        }

        redirectAttributes.addFlashAttribute(SUCCESS_ATTRIBUTE, UserMessage.UPDATED.getKey());

        return REDIRECT_TO_LIST;

    }

    @PostMapping("/{id}/deactivate")
    public String deactivate(@PathVariable Long id,
                             @AuthenticationPrincipal CurrentUser currentUser,
                             RedirectAttributes redirectAttributes) {

        userService.deactivate(id, currentUser.getId());

        redirectAttributes.addFlashAttribute(SUCCESS_ATTRIBUTE, UserMessage.DEACTIVATED.getKey());

        return REDIRECT_TO_LIST;

    }

    @PostMapping("/{id}/activate")
    public String activate(@PathVariable Long id, RedirectAttributes redirectAttributes) {

        userService.activate(id);

        redirectAttributes.addFlashAttribute(SUCCESS_ATTRIBUTE, UserMessage.ACTIVATED.getKey());

        return REDIRECT_TO_LIST;

    }

    @PostMapping("/{id}/reset-password")
    public String resetPassword(@PathVariable Long id,
                                @AuthenticationPrincipal CurrentUser currentUser,
                                RedirectAttributes redirectAttributes) {

        userService.resetPassword(id, currentUser.getId());

        redirectAttributes.addFlashAttribute(SUCCESS_ATTRIBUTE, UserMessage.PASSWORD_RESET.getKey());

        return REDIRECT_TO_LIST;

    }

    @PostMapping("/{id}/roles/{role}")
    public String addRole(@PathVariable Long id,
                          @PathVariable RoleName role) {

        userService.addRole(id, role);

        return REDIRECT_TO_LIST;

    }

    @PostMapping("/{id}/roles/{role}/remove")
    public String removeRole(@PathVariable Long id,
                             @PathVariable RoleName role) {

        userService.removeRole(id, role);

        return REDIRECT_TO_LIST;

    }

    @ExceptionHandler(UserChangeNotAllowedException.class)
    public String handleNotAllowed(UserChangeNotAllowedException exception, RedirectAttributes redirectAttributes) {

        redirectAttributes.addFlashAttribute(ERROR_ATTRIBUTE, messageOf(exception.getReason()).getKey());

        return REDIRECT_TO_LIST;

    }

    private static UserMessage messageOf(UserChangeNotAllowedException.Reason reason) {
        return switch (reason) {
            case ROLE_NOT_ASSIGNABLE -> UserMessage.ROLE_NOT_ASSIGNABLE;
            case OWNER_ROLES         -> UserMessage.OWNER_ROLES;
            case OWNER_LOCKED        -> UserMessage.OWNER_LOCKED;
            case SELF_DEACTIVATION   -> UserMessage.SELF_DEACTIVATION;
            case TEACHER_HAS_LESSONS -> UserMessage.TEACHER_HAS_LESSONS;
            case SELF_PASSWORD_RESET -> UserMessage.SELF_PASSWORD_RESET;
        };
    }

}
