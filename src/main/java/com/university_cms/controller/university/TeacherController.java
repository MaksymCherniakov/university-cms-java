package com.university_cms.controller.university;

import com.university_cms.config.security.CanCreateTeacher;
import com.university_cms.config.security.CanDeleteTeacher;
import com.university_cms.config.security.CanUpdateTeacher;
import com.university_cms.controller.enums.message.TeacherMessage;
import com.university_cms.dto.form.university.TeacherForm;
import com.university_cms.exception.university.TeacherHasLessonsException;
import com.university_cms.exception.university.TeacherHasOtherRolesException;
import com.university_cms.exception.user.EmailTakenException;
import com.university_cms.model.enums.RoleName;
import com.university_cms.service.university.DepartmentService;
import com.university_cms.service.university.TeacherService;
import com.university_cms.service.user.CurrentUser;
import jakarta.persistence.EntityNotFoundException;
import jakarta.servlet.http.HttpServletResponse;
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

import java.io.IOException;
import java.util.Set;

@Controller
@RequestMapping("/teachers")
public class TeacherController {

    public static final String LIST_VIEW             = "teachers/list";
    public static final String DETAILS_VIEW          = "teachers/details";
    public static final String TEACHERS_ATTRIBUTE    = "teachers";
    public static final String TEACHER_ATTRIBUTE     = "teacher";
    public static final String FORM_ATTRIBUTE        = "teacherForm";
    public static final String DEPARTMENTS_ATTRIBUTE = "departments";
    public static final String OPEN_MODAL_ATTRIBUTE  = "openModal";
    public static final String TEACHER_ID_ATTRIBUTE  = "teacherId";
    public static final String SUCCESS_ATTRIBUTE     = "successMessageKey";
    public static final String ERROR_ATTRIBUTE       = "errorMessageKey";

    public static final String EMAIL_TAKEN_ERROR_CODE = "teachers.form.email.taken";

    private static final Set<RoleName> FORM_ROLES = Set.of(RoleName.STAFF, RoleName.ADMIN, RoleName.OWNER);

    private static final String EMAIL_FIELD      = "email";
    private static final String REDIRECT_TO_LIST = "redirect:/teachers";

    private final TeacherService    teacherService;
    private final DepartmentService departmentService;

    public TeacherController(TeacherService teacherService, DepartmentService departmentService) {
        this.teacherService    = teacherService;
        this.departmentService = departmentService;
    }

    @GetMapping
    public String list(Model model,
                       @AuthenticationPrincipal CurrentUser currentUser) {

        model.addAttribute(TEACHERS_ATTRIBUTE, teacherService.findAllRows());

        if (currentUser.hasAnyRole(FORM_ROLES)) {
            model.addAttribute(FORM_ATTRIBUTE, new TeacherForm());
            model.addAttribute(DEPARTMENTS_ATTRIBUTE, departmentService.findAllRows());
        }

        return LIST_VIEW;

    }

    @GetMapping("/{id}")
    public String details(@PathVariable Long id,
                          Model model) {
        model.addAttribute(TEACHER_ATTRIBUTE, teacherService.findWithSubjects(id));
        return DETAILS_VIEW;
    }

    @CanCreateTeacher
    @PostMapping
    public String create(@Valid @ModelAttribute(FORM_ATTRIBUTE) TeacherForm form,
                         BindingResult bindingResult,
                         Model model,
                         RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors()) {
            return listViewWithOpenModal(model);
        }

        try {
            teacherService.create(form);
        } catch (EmailTakenException _) {
            bindingResult.rejectValue(EMAIL_FIELD, EMAIL_TAKEN_ERROR_CODE);
            return listViewWithOpenModal(model);
        }

        redirectAttributes.addFlashAttribute(SUCCESS_ATTRIBUTE, TeacherMessage.CREATED.getKey());

        return REDIRECT_TO_LIST;

    }

    @CanUpdateTeacher
    @PostMapping("/{id}")
    public String update(@PathVariable Long id,
                         @Valid @ModelAttribute(FORM_ATTRIBUTE) TeacherForm form,
                         BindingResult bindingResult,
                         Model model,
                         RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors()) {
            return editViewWithOpenModal(id, model);
        }

        try {
            teacherService.update(id, form);
        } catch (EmailTakenException _) {
            bindingResult.rejectValue(EMAIL_FIELD, EMAIL_TAKEN_ERROR_CODE);
            return editViewWithOpenModal(id, model);
        }

        redirectAttributes.addFlashAttribute(SUCCESS_ATTRIBUTE, TeacherMessage.UPDATED.getKey());

        return REDIRECT_TO_LIST;

    }

    @CanDeleteTeacher
    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id,
                         RedirectAttributes redirectAttributes) {

        try {
            teacherService.delete(id);
            redirectAttributes.addFlashAttribute(SUCCESS_ATTRIBUTE, TeacherMessage.DELETED.getKey());
        } catch (TeacherHasLessonsException _) {
            redirectAttributes.addFlashAttribute(ERROR_ATTRIBUTE, TeacherMessage.HAS_LESSONS.getKey());
        } catch (TeacherHasOtherRolesException _) {
            redirectAttributes.addFlashAttribute(ERROR_ATTRIBUTE, TeacherMessage.HAS_OTHER_ROLES.getKey());
        }

        return REDIRECT_TO_LIST;

    }

    @ExceptionHandler(EntityNotFoundException.class)
    public void handleNotFound(EntityNotFoundException exception,
                               HttpServletResponse response) throws IOException {
        response.sendError(HttpServletResponse.SC_NOT_FOUND, exception.getMessage());
    }

    private String editViewWithOpenModal(Long id, Model model) {

        model.addAttribute(TEACHER_ID_ATTRIBUTE, id);

        return listViewWithOpenModal(model);

    }

    private String listViewWithOpenModal(Model model) {

        model.addAttribute(OPEN_MODAL_ATTRIBUTE, true);
        model.addAttribute(TEACHERS_ATTRIBUTE, teacherService.findAllRows());
        model.addAttribute(DEPARTMENTS_ATTRIBUTE, departmentService.findAllRows());

        return LIST_VIEW;

    }

}
