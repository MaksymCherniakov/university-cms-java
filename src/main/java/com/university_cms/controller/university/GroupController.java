package com.university_cms.controller.university;

import com.university_cms.config.security.CanCreateGroup;
import com.university_cms.config.security.CanDeleteGroup;
import com.university_cms.config.security.CanManageGroupStudents;
import com.university_cms.config.security.CanUpdateGroup;
import com.university_cms.dto.form.university.GroupForm;
import com.university_cms.dto.form.university.GroupStudentForm;
import com.university_cms.exception.university.GroupHasLessonsException;
import com.university_cms.exception.university.GroupHasStudentsException;
import com.university_cms.exception.university.GroupNameTakenException;
import com.university_cms.exception.university.StudentInactiveException;
import com.university_cms.model.enums.RoleName;
import com.university_cms.service.university.FacultyService;
import com.university_cms.service.university.GroupService;
import jakarta.persistence.EntityNotFoundException;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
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

/**
 * Groups: every logged-in user reads the list and the page of a group; STAFF, ADMIN and OWNER create and change
 * groups. The rules of access are in SecurityConfig and in the annotations of the methods of this controller.
 * <p>
 * Creating and editing are done in one modal window on the list page. When the form has errors, the list page is
 * shown again with the window open ("openModal"), so the user sees the errors near the fields and keeps what they
 * typed. The edit window has the id of the group in the model ("groupId").
 * <p>
 * The students of a group are added and removed on the page of the group; only the roles that manage them get the
 * list of students to choose from.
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
    public static final String ERROR_ATTRIBUTE      = "errorMessageKey";

    public static final String STUDENT_FORM_ATTRIBUTE       = "groupStudentForm";
    public static final String STUDENT_CANDIDATES_ATTRIBUTE = "studentCandidates";

    /** The code of the error "the faculty already has a group with this name"; the text is in messages.properties. */
    public static final String NAME_TAKEN_ERROR_CODE = "groups.form.name.taken";

    /** The code of the error "the student is deactivated"; the text is in messages.properties. */
    public static final String STUDENT_INACTIVE_ERROR_CODE = "groups.students.inactive";

    private static final String NAME_FIELD        = "name";
    private static final String STUDENT_FIELD     = "studentId";
    private static final String REDIRECT_TO_LIST  = "redirect:/groups";
    private static final String REDIRECT_TO_GROUP = "redirect:/groups/";

    /** The roles that manage the students of a group; the page of a group gives the list of students only to them. */
    private static final Set<String> STUDENT_MANAGER_AUTHORITIES =
            Set.of("ROLE_" + RoleName.STAFF, "ROLE_" + RoleName.ADMIN, "ROLE_" + RoleName.OWNER);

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
    public String details(@PathVariable Long id,
                          Model model,
                          Authentication authentication) {

        model.addAttribute(STUDENT_FORM_ATTRIBUTE, new GroupStudentForm());

        return detailsView(id, model, authentication);

    }

    @CanDeleteGroup
    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id,
                         RedirectAttributes redirectAttributes) {

        try {
            groupService.deleteById(id);
            redirectAttributes.addFlashAttribute(SUCCESS_ATTRIBUTE, GroupMessage.DELETED.getKey());
        } catch (GroupHasLessonsException _) {
            redirectAttributes.addFlashAttribute(ERROR_ATTRIBUTE, GroupMessage.HAS_LESSONS.getKey());
        } catch (GroupHasStudentsException _) {
            redirectAttributes.addFlashAttribute(ERROR_ATTRIBUTE, GroupMessage.HAS_STUDENTS.getKey());
        }

        return REDIRECT_TO_LIST;

    }

    @CanManageGroupStudents
    @PostMapping("/{id}/students")
    public String addStudent(@PathVariable Long id,
                             @Valid @ModelAttribute(STUDENT_FORM_ATTRIBUTE) GroupStudentForm form,
                             BindingResult bindingResult,
                             Model model,
                             Authentication authentication,
                             RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors()) {
            return detailsView(id, model, authentication);
        }

        try {
            groupService.addStudent(id, form.getStudentId());
        } catch (StudentInactiveException _) {
            bindingResult.rejectValue(STUDENT_FIELD, STUDENT_INACTIVE_ERROR_CODE);
            return detailsView(id, model, authentication);
        }

        redirectAttributes.addFlashAttribute(SUCCESS_ATTRIBUTE, GroupMessage.STUDENT_ADDED.getKey());

        return REDIRECT_TO_GROUP + id;

    }

    @CanManageGroupStudents
    @PostMapping("/{id}/students/{studentId}/remove")
    public String removeStudent(@PathVariable Long id,
                                @PathVariable Long studentId,
                                RedirectAttributes redirectAttributes) {

        groupService.removeStudent(id, studentId);

        redirectAttributes.addFlashAttribute(SUCCESS_ATTRIBUTE, GroupMessage.STUDENT_REMOVED.getKey());

        return REDIRECT_TO_GROUP + id;

    }

    @CanCreateGroup
    @PostMapping
    public String create(@Valid @ModelAttribute(FORM_ATTRIBUTE) GroupForm form,
                         BindingResult bindingResult,
                         Model model,
                         RedirectAttributes redirectAttributes) {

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

    @CanUpdateGroup
    @PostMapping("/{id}")
    public String update(@PathVariable Long id,
                         @Valid @ModelAttribute(FORM_ATTRIBUTE) GroupForm form,
                         BindingResult bindingResult,
                         Model model,
                         RedirectAttributes redirectAttributes) {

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
    public void handleNotFound(EntityNotFoundException exception,
                               HttpServletResponse response) throws IOException {
        response.sendError(HttpServletResponse.SC_NOT_FOUND, exception.getMessage());
    }

    private String editViewWithOpenModal(Long id, Model model) {

        model.addAttribute(GROUP_ID_ATTRIBUTE, id);

        return listViewWithOpenModal(model);

    }

    private String detailsView(Long id, Model model, Authentication authentication) {

        model.addAttribute(GROUP_ATTRIBUTE, groupService.findDetails(id));

        if (canManageStudents(authentication)) {
            model.addAttribute(STUDENT_CANDIDATES_ATTRIBUTE, groupService.findStudentCandidates(id));
        }

        return DETAILS_VIEW;

    }

    private static boolean canManageStudents(Authentication authentication) {

        for (GrantedAuthority authority : authentication.getAuthorities()) {
            if (STUDENT_MANAGER_AUTHORITIES.contains(authority.getAuthority())) {
                return true;
            }
        }

        return false;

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
