package com.university_cms.controller.university;

import com.university_cms.dto.form.university.GroupForm;
import com.university_cms.exception.university.GroupNameTakenException;
import com.university_cms.service.university.FacultyService;
import com.university_cms.service.university.GroupService;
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
 * Groups: every logged-in user reads the list and the page of a group; STAFF, ADMIN and OWNER create and change
 * groups. The rules of access are in SecurityConfig and in the methods of GroupService.
 * <p>
 * Creating and editing are done in one modal window on the list page. When the form has errors, the list page is
 * shown again with the window open ("openModal"), so the user sees the errors near the fields and keeps what they
 * typed. The edit window has the id of the group in the model ("groupId").
 */
@Controller
@RequestMapping("/groups")
public class GroupController {

    public static final String LIST_VIEW            = "groups/list";
    public static final String DETAILS_VIEW         = "groups/details";
    public static final String GROUPS_ATTRIBUTE     = "groups";
    public static final String GROUP_ATTRIBUTE      = "group";
    public static final String GROUP_ID_ATTRIBUTE   = "groupId";
    public static final String FORM_ATTRIBUTE       = "groupForm";
    public static final String FACULTIES_ATTRIBUTE  = "faculties";
    public static final String OPEN_MODAL_ATTRIBUTE = "openModal";
    public static final String SUCCESS_ATTRIBUTE    = "successMessageKey";

    /** The code of the error "the faculty already has a group with this name"; the text is in messages.properties. */
    public static final String NAME_TAKEN_ERROR_CODE = "groups.form.name.taken";

    private static final String NAME_FIELD       = "name";
    private static final String REDIRECT_TO_LIST = "redirect:/groups";

    private final GroupService   groupService;
    private final FacultyService facultyService;

    public GroupController(GroupService groupService, FacultyService facultyService) {
        this.groupService   = groupService;
        this.facultyService = facultyService;
    }

    @GetMapping
    public String list(Model model) {

        model.addAttribute(FORM_ATTRIBUTE, new GroupForm());

        return listView(model);

    }

    @GetMapping("/{id}")
    public String details(@PathVariable Long id, Model model) {
        model.addAttribute(GROUP_ATTRIBUTE, groupService.findDetails(id));
        return DETAILS_VIEW;
    }

    /**
     * BindingResult must be right after the form: it holds the validation errors of this form.
     */
    @PostMapping
    public String create(@Valid @ModelAttribute(FORM_ATTRIBUTE) GroupForm form, BindingResult bindingResult,
                         Model model, RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors()) {
            return listViewWithOpenModal(model);
        }

        try {
            groupService.create(form);
        } catch (GroupNameTakenException _) {
            bindingResult.rejectValue(NAME_FIELD, NAME_TAKEN_ERROR_CODE);
            return listViewWithOpenModal(model);
        }

        redirectAttributes.addFlashAttribute(SUCCESS_ATTRIBUTE, GroupMessage.CREATED.getKey());

        return REDIRECT_TO_LIST;

    }

    @PostMapping("/{id}")
    public String update(@PathVariable Long id, @Valid @ModelAttribute(FORM_ATTRIBUTE) GroupForm form,
                         BindingResult bindingResult, Model model, RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors()) {
            return editViewWithOpenModal(id, model);
        }

        try {
            groupService.update(id, form);
        } catch (GroupNameTakenException _) {
            bindingResult.rejectValue(NAME_FIELD, NAME_TAKEN_ERROR_CODE);
            return editViewWithOpenModal(id, model);
        }

        redirectAttributes.addFlashAttribute(SUCCESS_ATTRIBUTE, GroupMessage.UPDATED.getKey());

        return REDIRECT_TO_LIST;

    }

    @ExceptionHandler(EntityNotFoundException.class)
    public void handleNotFound(EntityNotFoundException exception, HttpServletResponse response) throws IOException {
        response.sendError(HttpServletResponse.SC_NOT_FOUND, exception.getMessage());
    }

    /** The window of editing is the same window, the id of the group in the model makes the form post to it. */
    private String editViewWithOpenModal(Long id, Model model) {

        model.addAttribute(GROUP_ID_ATTRIBUTE, id);

        return listViewWithOpenModal(model);

    }

    private String listViewWithOpenModal(Model model) {

        model.addAttribute(OPEN_MODAL_ATTRIBUTE, true);

        return listView(model);

    }

    private String listView(Model model) {

        model.addAttribute(GROUPS_ATTRIBUTE, groupService.findAllRows());
        model.addAttribute(FACULTIES_ATTRIBUTE, facultyService.findAllRows());

        return LIST_VIEW;

    }

}
