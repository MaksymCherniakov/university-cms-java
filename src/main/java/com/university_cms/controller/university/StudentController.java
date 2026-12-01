package com.university_cms.controller.university;

import com.university_cms.config.security.CanCreateStudent;
import com.university_cms.config.security.CanDeleteStudent;
import com.university_cms.config.security.CanManageGroupStudents;
import com.university_cms.config.security.CanUpdateStudent;
import com.university_cms.controller.enums.message.StudentMessage;
import com.university_cms.dto.form.university.StudentForm;
import com.university_cms.dto.form.university.StudentGroupForm;
import com.university_cms.exception.university.StudentHasOtherRolesException;
import com.university_cms.exception.university.StudentInactiveException;
import com.university_cms.exception.user.EmailTakenException;
import com.university_cms.service.university.GroupService;
import com.university_cms.service.university.StudentService;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.IOException;

import static com.university_cms.service.university.StudentService.ALL_GROUPS;

/**
 * Students: STAFF, ADMIN and OWNER see the list, create students and assign them to groups; only ADMIN and OWNER
 * change the data of a student (the rules of access are in SecurityConfig and in the annotations of the methods).
 * <p>
 * Creating and editing are done in one modal window on the list page. When the form has errors, the list page is
 * shown again with the window open ("openModal"), so the user sees the errors near the fields and keeps what they
 * typed. The edit window has the id of the student in the model ("studentId").
 * <p>
 * The list is shown by pages and can be filtered by group: "?group=all" (the default), "?group=none" (students without
 * a group) or "?group={id}". The filter goes back to the page ("groupFilter"), so the links to the other pages keep it.
 * <p>
 * Assigning and removing use the same service methods as the page of a group, so the rules are the same. The forms
 * send the filter and the page too, and the user comes back to the same place of the list.
 */
@Controller
@RequestMapping("/students")
public class StudentController {

    public static final String LIST_VIEW              = "students/list";
    public static final String STUDENT_PAGE_ATTRIBUTE = "studentPage";
    public static final String GROUPS_ATTRIBUTE       = "groups";
    public static final String GROUP_FILTER_ATTRIBUTE = "groupFilter";
    public static final String SUCCESS_ATTRIBUTE      = "successMessageKey";
    public static final String ERROR_ATTRIBUTE        = "errorMessageKey";
    public static final String FORM_ATTRIBUTE         = "studentForm";
    public static final String OPEN_MODAL_ATTRIBUTE   = "openModal";
    public static final String STUDENT_ID_ATTRIBUTE   = "studentId";

    public static final String GROUP_PARAMETER = "group";
    public static final String PAGE_PARAMETER  = "page";

    public static final String EMAIL_TAKEN_ERROR_CODE = "students.form.email.taken";

    private static final String EMAIL_FIELD      = "email";
    private static final String REDIRECT_TO_LIST = "redirect:/students";

    private final StudentService studentService;
    private final GroupService   groupService;

    public StudentController(StudentService studentService, GroupService groupService) {
        this.studentService = studentService;
        this.groupService   = groupService;
    }

    @GetMapping
    public String list(@RequestParam(name = GROUP_PARAMETER, defaultValue = ALL_GROUPS) String group,
                       @RequestParam(name = PAGE_PARAMETER, defaultValue = "0") int page,
                       Model model) {

        model.addAttribute(FORM_ATTRIBUTE, new StudentForm());

        return listView(group, page, model);

    }

    @CanCreateStudent
    @PostMapping
    public String create(@Valid @ModelAttribute(FORM_ATTRIBUTE) StudentForm form,
                         BindingResult bindingResult,
                         @RequestParam(name = GROUP_PARAMETER, defaultValue = ALL_GROUPS) String group,
                         @RequestParam(name = PAGE_PARAMETER, defaultValue = "0") int page,
                         Model model,
                         RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors()) {
            return listViewWithOpenModal(group, page, model);
        }

        try {
            studentService.create(form);
        } catch (EmailTakenException _) {
            bindingResult.rejectValue(EMAIL_FIELD, EMAIL_TAKEN_ERROR_CODE);
            return listViewWithOpenModal(group, page, model);
        }

        redirectAttributes.addFlashAttribute(SUCCESS_ATTRIBUTE, StudentMessage.CREATED.getKey());

        return redirectToList(group, page, redirectAttributes);

    }

    @CanUpdateStudent
    @PostMapping("/{id}")
    public String update(@PathVariable Long id,
                         @Valid @ModelAttribute(FORM_ATTRIBUTE) StudentForm form,
                         BindingResult bindingResult,
                         @RequestParam(name = GROUP_PARAMETER, defaultValue = ALL_GROUPS) String group,
                         @RequestParam(name = PAGE_PARAMETER, defaultValue = "0") int page,
                         Model model,
                         RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors()) {
            return editViewWithOpenModal(id, group, page, model);
        }

        try {
            studentService.update(id, form);
        } catch (EmailTakenException _) {
            bindingResult.rejectValue(EMAIL_FIELD, EMAIL_TAKEN_ERROR_CODE);
            return editViewWithOpenModal(id, group, page, model);
        }

        redirectAttributes.addFlashAttribute(SUCCESS_ATTRIBUTE, StudentMessage.UPDATED.getKey());

        return redirectToList(group, page, redirectAttributes);

    }

    @CanDeleteStudent
    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id,
                         @RequestParam(name = GROUP_PARAMETER, defaultValue = ALL_GROUPS) String group,
                         @RequestParam(name = PAGE_PARAMETER, defaultValue = "0") int page,
                         RedirectAttributes redirectAttributes) {

        try {
            studentService.delete(id);
            redirectAttributes.addFlashAttribute(SUCCESS_ATTRIBUTE, StudentMessage.DELETED.getKey());
        } catch (StudentHasOtherRolesException _) {
            redirectAttributes.addFlashAttribute(ERROR_ATTRIBUTE, StudentMessage.HAS_OTHER_ROLES.getKey());
        }

        return redirectToList(group, page, redirectAttributes);

    }

    @CanManageGroupStudents
    @PostMapping("/{id}/group")
    public String assignGroup(@PathVariable Long id,
                              @Valid @ModelAttribute StudentGroupForm form,
                              BindingResult bindingResult,
                              @RequestParam(name = GROUP_PARAMETER, defaultValue = ALL_GROUPS) String group,
                              @RequestParam(name = PAGE_PARAMETER, defaultValue = "0") int page,
                              RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute(ERROR_ATTRIBUTE, StudentMessage.GROUP_NOT_CHOSEN.getKey());
            return redirectToList(group, page, redirectAttributes);
        }

        try {
            groupService.addStudent(form.getGroupId(), id);
            redirectAttributes.addFlashAttribute(SUCCESS_ATTRIBUTE, StudentMessage.GROUP_ASSIGNED.getKey());
        } catch (StudentInactiveException _) {
            redirectAttributes.addFlashAttribute(ERROR_ATTRIBUTE, StudentMessage.INACTIVE.getKey());
        }

        return redirectToList(group, page, redirectAttributes);

    }

    @CanManageGroupStudents
    @PostMapping("/{id}/group/remove")
    public String removeGroup(@PathVariable Long id,
                              @Valid @ModelAttribute StudentGroupForm form,
                              BindingResult bindingResult,
                              @RequestParam(name = GROUP_PARAMETER, defaultValue = ALL_GROUPS) String group,
                              @RequestParam(name = PAGE_PARAMETER, defaultValue = "0") int page,
                              RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute(ERROR_ATTRIBUTE, StudentMessage.GROUP_NOT_CHOSEN.getKey());
            return redirectToList(group, page, redirectAttributes);
        }

        groupService.removeStudent(form.getGroupId(), id);

        redirectAttributes.addFlashAttribute(SUCCESS_ATTRIBUTE, StudentMessage.GROUP_REMOVED.getKey());

        return redirectToList(group, page, redirectAttributes);

    }

    @ExceptionHandler(EntityNotFoundException.class)
    public void handleNotFound(EntityNotFoundException exception,
                               HttpServletResponse response) throws IOException {
        response.sendError(HttpServletResponse.SC_NOT_FOUND, exception.getMessage());
    }

    private String editViewWithOpenModal(Long id, String group, int page, Model model) {

        model.addAttribute(STUDENT_ID_ATTRIBUTE, id);

        return listViewWithOpenModal(group, page, model);

    }

    private String listViewWithOpenModal(String group, int page, Model model) {

        model.addAttribute(OPEN_MODAL_ATTRIBUTE, true);

        return listView(group, page, model);

    }

    private String listView(String group, int page, Model model) {

        model.addAttribute(STUDENT_PAGE_ATTRIBUTE, studentService.findPage(group, page));
        model.addAttribute(GROUPS_ATTRIBUTE, groupService.findAllOptions());
        model.addAttribute(GROUP_FILTER_ATTRIBUTE, group);

        return LIST_VIEW;

    }

    private static String redirectToList(String group, int page, RedirectAttributes redirectAttributes) {

        redirectAttributes.addAttribute(GROUP_PARAMETER, group);
        redirectAttributes.addAttribute(PAGE_PARAMETER, page);

        return REDIRECT_TO_LIST;

    }

}
