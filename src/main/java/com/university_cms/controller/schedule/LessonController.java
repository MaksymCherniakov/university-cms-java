package com.university_cms.controller.schedule;

import com.university_cms.config.security.CanManageLessons;
import com.university_cms.controller.enums.message.LessonMessage;
import com.university_cms.dto.form.schedule.LessonForm;
import com.university_cms.exception.schedule.LessonCancelledException;
import com.university_cms.exception.schedule.LessonConflictException;
import com.university_cms.exception.schedule.LessonDateInPastException;
import com.university_cms.exception.schedule.LessonInPastException;
import com.university_cms.exception.schedule.TeacherInactiveException;
import com.university_cms.model.enums.LessonType;
import com.university_cms.service.schedule.LessonService;
import com.university_cms.service.schedule.RoomService;
import com.university_cms.service.schedule.ScheduleView;
import com.university_cms.service.schedule.TimeSlotService;
import com.university_cms.service.university.GroupService;
import com.university_cms.service.university.SubjectService;
import com.university_cms.service.university.TeacherService;
import com.university_cms.service.time.CurrentDate;
import com.university_cms.service.user.CurrentUser;
import jakarta.persistence.EntityNotFoundException;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.IOException;
import java.time.LocalDate;
import java.util.Locale;

@Controller
@RequestMapping("/lessons")
public class LessonController {

    public static final String LIST_VIEW             = "lessons/list";
    public static final String LESSONS_ATTRIBUTE     = "lessons";
    public static final String FORM_ATTRIBUTE        = "lessonForm";
    public static final String SUBJECTS_ATTRIBUTE    = "subjects";
    public static final String TEACHERS_ATTRIBUTE    = "teachers";
    public static final String ROOMS_ATTRIBUTE       = "rooms";
    public static final String TIME_SLOTS_ATTRIBUTE  = "timeSlots";
    public static final String GROUPS_ATTRIBUTE      = "groups";
    public static final String TYPES_ATTRIBUTE       = "types";
    public static final String DATE_ATTRIBUTE        = "date";
    public static final String VIEW_ATTRIBUTE        = "view";
    public static final String VIEWS_ATTRIBUTE       = "views";
    public static final String CONFLICTS_ATTRIBUTE   = "conflicts";
    public static final String RESTORE_CONFLICTS_ATTRIBUTE = "restoreConflicts";
    public static final String OPEN_MODAL_ATTRIBUTE  = "openModal";
    public static final String LESSON_ID_ATTRIBUTE   = "lessonId";
    public static final String SUCCESS_ATTRIBUTE     = "successMessageKey";
    public static final String ERROR_ATTRIBUTE       = "errorMessageKey";

    public static final String DATE_PARAMETER = "date";
    public static final String VIEW_PARAMETER = "view";

    public static final String DATE_PAST_ERROR_CODE         = "lessons.form.date.past";
    public static final String TEACHER_INACTIVE_ERROR_CODE  = "lessons.form.teacher.inactive";

    private static final String DATE_FIELD       = "date";
    private static final String TEACHER_FIELD    = "teacherId";
    private static final String DEFAULT_VIEW     = "day";
    private static final String REDIRECT_TO_LIST = "redirect:/lessons";

    private final LessonService   lessonService;
    private final SubjectService  subjectService;
    private final TeacherService  teacherService;
    private final RoomService     roomService;
    private final TimeSlotService timeSlotService;
    private final GroupService    groupService;
    private final CurrentDate     currentDate;

    public LessonController(LessonService lessonService, SubjectService subjectService,
                            TeacherService teacherService, RoomService roomService,
                            TimeSlotService timeSlotService, GroupService groupService,
                            CurrentDate currentDate) {

        this.lessonService   = lessonService;
        this.subjectService  = subjectService;
        this.teacherService  = teacherService;
        this.roomService     = roomService;
        this.timeSlotService = timeSlotService;
        this.groupService    = groupService;
        this.currentDate     = currentDate;

    }

    @CanManageLessons
    @GetMapping
    public String list(@RequestParam(name = DATE_PARAMETER, required = false)
                       @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                       @RequestParam(name = VIEW_PARAMETER, defaultValue = DEFAULT_VIEW) ScheduleView view,
                       Model model,
                       @AuthenticationPrincipal CurrentUser currentUser) {

        model.addAttribute(FORM_ATTRIBUTE, new LessonForm());

        return listView(dateOrToday(date), view, model, currentUser);

    }

    @CanManageLessons
    @PostMapping
    public String create(@Valid @ModelAttribute(FORM_ATTRIBUTE) LessonForm form,
                         BindingResult bindingResult,
                         @RequestParam(name = VIEW_PARAMETER, defaultValue = DEFAULT_VIEW) ScheduleView view,
                         Model model,
                         RedirectAttributes redirectAttributes,
                         @AuthenticationPrincipal CurrentUser currentUser) {

        if (bindingResult.hasErrors()) {
            return listViewWithOpenModal(form, view, model, currentUser);
        }

        try {
            lessonService.create(form, currentUser);
        } catch (LessonDateInPastException _) {
            bindingResult.rejectValue(DATE_FIELD, DATE_PAST_ERROR_CODE);
            return listViewWithOpenModal(form, view, model, currentUser);
        } catch (TeacherInactiveException _) {
            bindingResult.rejectValue(TEACHER_FIELD, TEACHER_INACTIVE_ERROR_CODE);
            return listViewWithOpenModal(form, view, model, currentUser);
        } catch (LessonConflictException exception) {
            model.addAttribute(CONFLICTS_ATTRIBUTE, exception.getConflicts());
            return listViewWithOpenModal(form, view, model, currentUser);
        }

        redirectAttributes.addFlashAttribute(SUCCESS_ATTRIBUTE, LessonMessage.CREATED.getKey());

        return redirectToList(form.getDate(), view, redirectAttributes);

    }

    @CanManageLessons
    @PostMapping("/{id}")
    public String update(@PathVariable Long id,
                         @Valid @ModelAttribute(FORM_ATTRIBUTE) LessonForm form,
                         BindingResult bindingResult,
                         @RequestParam(name = VIEW_PARAMETER, defaultValue = DEFAULT_VIEW) ScheduleView view,
                         Model model,
                         RedirectAttributes redirectAttributes,
                         @AuthenticationPrincipal CurrentUser currentUser) {

        if (bindingResult.hasErrors()) {
            return editViewWithOpenModal(id, form, view, model, currentUser);
        }

        try {
            lessonService.update(id, form, currentUser);
        } catch (LessonDateInPastException _) {
            bindingResult.rejectValue(DATE_FIELD, DATE_PAST_ERROR_CODE);
            return editViewWithOpenModal(id, form, view, model, currentUser);
        } catch (TeacherInactiveException _) {
            bindingResult.rejectValue(TEACHER_FIELD, TEACHER_INACTIVE_ERROR_CODE);
            return editViewWithOpenModal(id, form, view, model, currentUser);
        } catch (LessonConflictException exception) {
            model.addAttribute(CONFLICTS_ATTRIBUTE, exception.getConflicts());
            return editViewWithOpenModal(id, form, view, model, currentUser);
        } catch (LessonInPastException _) {
            redirectAttributes.addFlashAttribute(ERROR_ATTRIBUTE, LessonMessage.IS_PAST.getKey());
            return redirectToList(form.getDate(), view, redirectAttributes);
        } catch (LessonCancelledException _) {
            redirectAttributes.addFlashAttribute(ERROR_ATTRIBUTE, LessonMessage.IS_CANCELLED.getKey());
            return redirectToList(form.getDate(), view, redirectAttributes);
        }

        redirectAttributes.addFlashAttribute(SUCCESS_ATTRIBUTE, LessonMessage.UPDATED.getKey());

        return redirectToList(form.getDate(), view, redirectAttributes);

    }

    @CanManageLessons
    @PostMapping("/{id}/cancel")
    public String cancel(@PathVariable Long id,
                         @RequestParam(name = DATE_PARAMETER, required = false)
                         @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                         @RequestParam(name = VIEW_PARAMETER, defaultValue = DEFAULT_VIEW) ScheduleView view,
                         RedirectAttributes redirectAttributes,
                         @AuthenticationPrincipal CurrentUser currentUser) {

        try {
            lessonService.cancel(id, currentUser);
            redirectAttributes.addFlashAttribute(SUCCESS_ATTRIBUTE, LessonMessage.CANCELLED.getKey());
        } catch (LessonInPastException _) {
            redirectAttributes.addFlashAttribute(ERROR_ATTRIBUTE, LessonMessage.IS_PAST.getKey());
        }

        return redirectToList(dateOrToday(date), view, redirectAttributes);

    }

    @CanManageLessons
    @PostMapping("/{id}/restore")
    public String restore(@PathVariable Long id,
                          @RequestParam(name = DATE_PARAMETER, required = false)
                          @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                          @RequestParam(name = VIEW_PARAMETER, defaultValue = DEFAULT_VIEW) ScheduleView view,
                          Model model,
                          RedirectAttributes redirectAttributes,
                          @AuthenticationPrincipal CurrentUser currentUser) {

        try {
            lessonService.restore(id, currentUser);
            redirectAttributes.addFlashAttribute(SUCCESS_ATTRIBUTE, LessonMessage.RESTORED.getKey());
        } catch (LessonInPastException _) {
            redirectAttributes.addFlashAttribute(ERROR_ATTRIBUTE, LessonMessage.IS_PAST.getKey());
        } catch (LessonConflictException exception) {
            model.addAttribute(FORM_ATTRIBUTE, new LessonForm());
            model.addAttribute(RESTORE_CONFLICTS_ATTRIBUTE, exception.getConflicts());
            return listView(dateOrToday(date), view, model, currentUser);
        }

        return redirectToList(dateOrToday(date), view, redirectAttributes);

    }

    @ExceptionHandler(EntityNotFoundException.class)
    public void handleNotFound(EntityNotFoundException exception,
                               HttpServletResponse response) throws IOException {
        response.sendError(HttpServletResponse.SC_NOT_FOUND, exception.getMessage());
    }

    private String editViewWithOpenModal(Long id, LessonForm form, ScheduleView view, Model model,
                                         CurrentUser currentUser) {

        model.addAttribute(LESSON_ID_ATTRIBUTE, id);

        return listViewWithOpenModal(form, view, model, currentUser);

    }

    private String listViewWithOpenModal(LessonForm form, ScheduleView view, Model model, CurrentUser currentUser) {

        model.addAttribute(OPEN_MODAL_ATTRIBUTE, true);

        return listView(dateOrToday(form.getDate()), view, model, currentUser);

    }

    private String listView(LocalDate date, ScheduleView view, Model model, CurrentUser currentUser) {

        model.addAttribute(DATE_ATTRIBUTE, date);
        model.addAttribute(VIEW_ATTRIBUTE, view);
        model.addAttribute(VIEWS_ATTRIBUTE, ScheduleView.values());
        model.addAttribute(LESSONS_ATTRIBUTE, lessonService.findManageRows(date, view, currentUser));
        model.addAttribute(SUBJECTS_ATTRIBUTE, subjectService.findAllRows());
        model.addAttribute(TEACHERS_ATTRIBUTE, teacherService.findActiveRows());
        model.addAttribute(ROOMS_ATTRIBUTE, roomService.findAllRows());
        model.addAttribute(TIME_SLOTS_ATTRIBUTE, timeSlotService.findAllRows());
        model.addAttribute(GROUPS_ATTRIBUTE, groupService.findAllOptions());
        model.addAttribute(TYPES_ATTRIBUTE, LessonType.values());

        return LIST_VIEW;

    }

    private LocalDate dateOrToday(LocalDate date) {
        return date == null ? currentDate.today() : date;
    }

    private static String redirectToList(LocalDate date, ScheduleView view, RedirectAttributes redirectAttributes) {

        redirectAttributes.addAttribute(DATE_PARAMETER, date.toString());
        redirectAttributes.addAttribute(VIEW_PARAMETER, view.name().toLowerCase(Locale.ROOT));

        return REDIRECT_TO_LIST;

    }

}
