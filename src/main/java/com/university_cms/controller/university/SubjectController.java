package com.university_cms.controller.university;

import com.university_cms.config.security.CanCreateSubject;
import com.university_cms.config.security.CanDeleteSubject;
import com.university_cms.config.security.CanUpdateSubject;
import com.university_cms.controller.enums.message.SubjectMessage;
import com.university_cms.dto.form.university.SubjectForm;
import com.university_cms.exception.university.SubjectInUseException;
import com.university_cms.service.university.DepartmentService;
import com.university_cms.service.university.SubjectService;
import jakarta.persistence.EntityNotFoundException;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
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

/**
 * Subjects ("courses"): everyone reads the list (US-57); STAFF, ADMIN and OWNER create and change subjects (US-39);
 * only ADMIN and OWNER delete them (US-53).
 * The rules of access are in SecurityConfig and in the annotations of the methods of this controller.
 * <p>
 * Creating and editing are done in one modal window on the list page. When the form has errors, the list page is
 * shown again with the window open ("openModal"), so the user sees the errors near the fields and keeps what they
 * typed. The edit window has the id of the subject in the model ("subjectId").
 */
@Controller
@RequestMapping("/subjects")
public class SubjectController {

    public static final String LIST_VIEW                = "subjects/list";
    public static final String SUBJECTS_ATTRIBUTE       = "subjects";
    public static final String FORM_ATTRIBUTE           = "subjectForm";
    public static final String SUBJECT_ID_ATTRIBUTE     = "subjectId";
    public static final String DEPARTMENTS_ATTRIBUTE    = "departments";
    public static final String OPEN_MODAL_ATTRIBUTE     = "openModal";
    public static final String SUCCESS_ATTRIBUTE        = "successMessageKey";
    public static final String ERROR_ATTRIBUTE          = "errorMessageKey";

    private static final String REDIRECT_TO_LIST = "redirect:/subjects";

    private final SubjectService    subjectService;
    private final DepartmentService departmentService;

    public SubjectController(SubjectService subjectService, DepartmentService departmentService) {
        this.subjectService     = subjectService;
        this.departmentService  = departmentService;
    }

    @GetMapping
    public String list(Model model) {

        model.addAttribute(FORM_ATTRIBUTE, new SubjectForm());

        return listView(model);

    }

    @CanCreateSubject
    @PostMapping
    public String create(@Valid @ModelAttribute(FORM_ATTRIBUTE) SubjectForm form,
                         BindingResult bindingResult,
                         Model model,
                         RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors()) {
            return listViewWithOpenModal(model);
        }

        subjectService.create(form);

        redirectAttributes.addFlashAttribute(SUCCESS_ATTRIBUTE, SubjectMessage.CREATED.getKey());

        return REDIRECT_TO_LIST;

    }

    @CanUpdateSubject
    @PostMapping("/{id}")
    public String update(@PathVariable Long id,
                         @Valid @ModelAttribute(FORM_ATTRIBUTE) SubjectForm form,
                         BindingResult bindingResult,
                         Model model,
                         RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors()) {
            model.addAttribute(SUBJECT_ID_ATTRIBUTE, id);
            return listViewWithOpenModal(model);
        }

        subjectService.update(id, form);

        redirectAttributes.addFlashAttribute(SUCCESS_ATTRIBUTE, SubjectMessage.UPDATED.getKey());

        return REDIRECT_TO_LIST;

    }

    @CanDeleteSubject
    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id,
                         RedirectAttributes redirectAttributes) {

        try {
            subjectService.deleteById(id);
            redirectAttributes.addFlashAttribute(SUCCESS_ATTRIBUTE, SubjectMessage.DELETED.getKey());
        } catch (SubjectInUseException _) {
            redirectAttributes.addFlashAttribute(ERROR_ATTRIBUTE, SubjectMessage.IN_USE.getKey());
        }

        return REDIRECT_TO_LIST;

    }

    @ExceptionHandler(EntityNotFoundException.class)
    public void handleNotFound(EntityNotFoundException exception,
                               HttpServletResponse response) throws IOException {
        response.sendError(HttpServletResponse.SC_NOT_FOUND, exception.getMessage());
    }

    private String listViewWithOpenModal(Model model) {

        model.addAttribute(OPEN_MODAL_ATTRIBUTE, true);

        return listView(model);

    }

    private String listView(Model model) {

        model.addAttribute(SUBJECTS_ATTRIBUTE, subjectService.findAllRows());
        model.addAttribute(DEPARTMENTS_ATTRIBUTE, departmentService.findAllRows());

        return LIST_VIEW;

    }

}
