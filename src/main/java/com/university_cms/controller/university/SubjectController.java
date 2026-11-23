package com.university_cms.controller.university;

import com.university_cms.dto.form.university.SubjectForm;
import com.university_cms.service.university.DepartmentService;
import com.university_cms.service.university.SubjectService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Subjects ("courses"): everyone reads the list (US-57); STAFF, ADMIN and OWNER create subjects (US-39).
 * The rules of access are in SecurityConfig and in the methods of SubjectService.
 */
@Controller
@RequestMapping("/subjects")
public class SubjectController {

    public static final String LIST_VIEW = "subjects/list";
    public static final String FORM_VIEW = "subjects/form";
    public static final String SUBJECTS_ATTRIBUTE = "subjects";
    public static final String FORM_ATTRIBUTE = "subjectForm";
    public static final String DEPARTMENTS_ATTRIBUTE = "departments";
    public static final String SUCCESS_ATTRIBUTE = "successMessageKey";

    private static final String REDIRECT_TO_LIST = "redirect:/subjects";

    private final SubjectService    subjectService;
    private final DepartmentService departmentService;

    public SubjectController(SubjectService subjectService, DepartmentService departmentService) {
        this.subjectService     = subjectService;
        this.departmentService  = departmentService;
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute(SUBJECTS_ATTRIBUTE, subjectService.findAllRows());
        return LIST_VIEW;
    }

    @GetMapping("/new")
    public String newForm(Model model) {

        model.addAttribute(FORM_ATTRIBUTE, new SubjectForm());
        model.addAttribute(DEPARTMENTS_ATTRIBUTE, departmentService.findAllRows());

        return FORM_VIEW;

    }

    /**
     * BindingResult must be right after the form: it holds the validation errors of this form. With errors the page
     * of the form is shown again, and the user keeps what they typed.
     */
    @PostMapping
    public String create(@Valid @ModelAttribute(FORM_ATTRIBUTE) SubjectForm form, BindingResult bindingResult,
                         Model model, RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors()) {
            model.addAttribute(DEPARTMENTS_ATTRIBUTE, departmentService.findAllRows());
            return FORM_VIEW;
        }

        subjectService.create(form);

        redirectAttributes.addFlashAttribute(SUCCESS_ATTRIBUTE, "subjects.created");

        return REDIRECT_TO_LIST;

    }

}
