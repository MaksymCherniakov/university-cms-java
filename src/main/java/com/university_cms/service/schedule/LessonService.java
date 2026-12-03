package com.university_cms.service.schedule;

import com.university_cms.config.security.CanChangeOwnLesson;
import com.university_cms.dto.form.schedule.LessonForm;
import com.university_cms.dto.row.schedule.LessonManageRow;
import com.university_cms.dto.row.schedule.LessonRow;
import com.university_cms.dto.row.university.GroupRow;
import com.university_cms.dto.view.schedule.LessonConflict;
import com.university_cms.dto.view.schedule.LessonConflictKind;
import com.university_cms.exception.schedule.LessonCancelledException;
import com.university_cms.exception.schedule.LessonConflictException;
import com.university_cms.exception.schedule.LessonDateInPastException;
import com.university_cms.exception.schedule.LessonInPastException;
import com.university_cms.exception.schedule.LessonNotOwnedException;
import com.university_cms.exception.schedule.TeacherInactiveException;
import com.university_cms.model.enums.RoleName;
import com.university_cms.model.schedule.Lesson;
import com.university_cms.model.schedule.Room;
import com.university_cms.model.schedule.TimeSlot;
import com.university_cms.model.university.Group;
import com.university_cms.model.university.Subject;
import com.university_cms.model.university.Teacher;
import com.university_cms.model.user.User;
import com.university_cms.repository.schedule.LessonRepository;
import com.university_cms.repository.schedule.RoomRepository;
import com.university_cms.repository.schedule.TimeSlotRepository;
import com.university_cms.repository.university.GroupRepository;
import com.university_cms.repository.university.SubjectRepository;
import com.university_cms.repository.university.TeacherRepository;
import com.university_cms.service.mapper.schedule.LessonMapper;
import com.university_cms.service.time.CurrentDate;
import com.university_cms.service.user.CurrentUser;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Basic lesson CRUD. A lesson is not deleted, it is cancelled, and a cancelled lesson can be restored.
 * A lesson is not saved or restored when its teacher, room or a group is busy at that time (rules 1, 2, 3).
 * A teacher cancels and restores only own lessons ({@code cancelOwn}, {@code restoreOwn}).
 * Only ADMIN and OWNER create, change or cancel lessons of past days; a cancelled lesson is not changed.
 */
@Service
@Transactional(readOnly = true)
public class LessonService {

    private final LessonRepository      lessonRepository;
    private final SubjectRepository     subjectRepository;
    private final TeacherRepository     teacherRepository;
    private final RoomRepository        roomRepository;
    private final TimeSlotRepository    timeSlotRepository;
    private final GroupRepository       groupRepository;
    private final LessonMapper          lessonMapper;
    private final CurrentDate           currentDate;

    public LessonService(LessonRepository lessonRepository, SubjectRepository subjectRepository,
                         TeacherRepository teacherRepository, RoomRepository roomRepository,
                         TimeSlotRepository timeSlotRepository, GroupRepository groupRepository,
                         LessonMapper lessonMapper, CurrentDate currentDate) {

        this.lessonRepository   = lessonRepository;
        this.subjectRepository  = subjectRepository;
        this.teacherRepository  = teacherRepository;
        this.roomRepository     = roomRepository;
        this.timeSlotRepository = timeSlotRepository;
        this.groupRepository    = groupRepository;
        this.lessonMapper       = lessonMapper;
        this.currentDate        = currentDate;

    }

    public List<Lesson> findAll() {
        return lessonRepository.findAll();
    }

    public List<LessonManageRow> findManageRows(LocalDate date, ScheduleView view, CurrentUser currentUser) {

        SchedulePeriod period = SchedulePeriod.of(date, view);

        List<LessonManageRow> rows = new ArrayList<>();

        for (Lesson lesson : lessonRepository.findAllInPeriod(period.firstDay(), period.lastDay())) {

            List<Long> groupIds = lesson.getGroups().stream()
                    .map(Group::getId)
                    .sorted()
                    .toList();

            boolean canChange = !isPast(lesson.getDate()) || canChangePast(currentUser);

            rows.add(new LessonManageRow(toRow(lesson), canChange, lesson.getSubject().getId(),
                    lesson.getTeacher().getId(), lesson.getRoom().getId(), lesson.getTimeSlot().getId(), groupIds));

        }

        return rows;

    }

    static LessonRow toRow(Lesson lesson) {

        TimeSlot    timeSlot = lesson.getTimeSlot();
        User        teacher  = lesson.getTeacher().getUser();
        Room        room     = lesson.getRoom();

        List<String> groupNames = lesson.getGroups().stream()
                .map(group -> GroupRow.displayName(group.getFaculty().getShortName(), group.getName()))
                .sorted()
                .toList();

        return new LessonRow(lesson.getId(), lesson.getDate(), timeSlot.getPairNumber(), timeSlot.getStartTime(),
                timeSlot.getEndTime(), lesson.getSubject().getName(), lesson.getType(), teacher.getFirstName(),
                teacher.getLastName(), room.getBuilding(), room.getName(), lesson.isCancelled(), groupNames);

    }

    public Lesson findById(Long id) {
        return lessonRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Lesson %d not found".formatted(id)));
    }

    @Transactional
    public Lesson create(LessonForm form, CurrentUser currentUser) {

        checkDateIsNotPast(form.getDate(), currentUser);

        Subject    subject  = findSubject(form.getSubjectId());
        Teacher    teacher  = findTeacher(form.getTeacherId());
        Room       room     = findRoom(form.getRoomId());
        TimeSlot   timeSlot = findTimeSlot(form.getTimeSlotId());
        Set<Group> groups   = findGroups(form.getGroupIds());

        checkTeacherIsActive(teacher);

        checkNoConflicts(null, teacher, room, timeSlot, form.getDate(), groups);

        return lessonRepository.save(new Lesson(subject, teacher, room, timeSlot, form.getDate(), form.getType(),
                groups));

    }

    @Transactional
    public Lesson update(Long id, LessonForm form, CurrentUser currentUser) {

        Lesson lesson = findById(id);

        if (lesson.isCancelled()) {
            throw new LessonCancelledException(id);
        }

        checkLessonIsNotPast(lesson, currentUser);
        checkDateIsNotPast(form.getDate(), currentUser);

        Subject    subject  = findSubject(form.getSubjectId());
        Teacher    teacher  = findTeacher(form.getTeacherId());
        Room       room     = findRoom(form.getRoomId());
        TimeSlot   timeSlot = findTimeSlot(form.getTimeSlotId());
        Set<Group> groups   = findGroups(form.getGroupIds());

        if (!teacher.getId().equals(lesson.getTeacher().getId())) {
            checkTeacherIsActive(teacher);
        }

        checkNoConflicts(id, teacher, room, timeSlot, form.getDate(), groups);

        lessonMapper.update(form, subject, teacher, room, timeSlot, groups, lesson);

        return lesson;

    }

    @Transactional
    public Lesson cancel(Long id, CurrentUser currentUser) {
        return cancel(findById(id), currentUser);
    }

    @CanChangeOwnLesson
    @Transactional
    public Lesson cancelOwn(Long id, CurrentUser currentUser) {

        Lesson lesson = findById(id);

        checkLessonIsOwn(lesson, currentUser);

        return cancel(lesson, currentUser);

    }

    @Transactional
    public Lesson restore(Long id, CurrentUser currentUser) {
        return restore(findById(id), currentUser);
    }

    @CanChangeOwnLesson
    @Transactional
    public Lesson restoreOwn(Long id, CurrentUser currentUser) {

        Lesson lesson = findById(id);

        checkLessonIsOwn(lesson, currentUser);

        return restore(lesson, currentUser);

    }

    private Lesson cancel(Lesson lesson, CurrentUser currentUser) {

        if (lesson.isCancelled()) {
            return lesson;
        }

        checkLessonIsNotPast(lesson, currentUser);

        lesson.setCancelled(true);

        return lesson;

    }

    private Lesson restore(Lesson lesson, CurrentUser currentUser) {

        if (!lesson.isCancelled()) {
            return lesson;
        }

        checkLessonIsNotPast(lesson, currentUser);

        checkNoConflicts(lesson.getId(), lesson.getTeacher(), lesson.getRoom(), lesson.getTimeSlot(),
                lesson.getDate(), lesson.getGroups());

        lesson.setCancelled(false);

        return lesson;

    }

    private static void checkLessonIsOwn(Lesson lesson, CurrentUser currentUser) {
        if (!currentUser.getId().equals(lesson.getTeacher().getUser().getId())) {
            throw new LessonNotOwnedException(lesson.getId());
        }
    }

    private static void checkTeacherIsActive(Teacher teacher) {
        if (!teacher.getUser().isActive()) {
            throw new TeacherInactiveException(teacher.getId());
        }
    }

    private void checkLessonIsNotPast(Lesson lesson, CurrentUser currentUser) {
        if (isPast(lesson.getDate()) && !canChangePast(currentUser)) {
            throw new LessonInPastException(lesson.getId());
        }
    }

    private void checkDateIsNotPast(LocalDate date, CurrentUser currentUser) {
        if (isPast(date) && !canChangePast(currentUser)) {
            throw new LessonDateInPastException(date);
        }
    }

    private boolean isPast(LocalDate date) {
        return date.isBefore(currentDate.today());
    }

    private static boolean canChangePast(CurrentUser currentUser) {
        return currentUser.hasRole(RoleName.ADMIN) || currentUser.hasRole(RoleName.OWNER);
    }

    private void checkNoConflicts(Long lessonId, Teacher teacher, Room room, TimeSlot timeSlot, LocalDate date,
                                  Set<Group> groups) {

        Set<Long> groupIds = groups.stream()
                .map(Group::getId)
                .collect(Collectors.toSet());

        List<LessonConflict> conflicts = new ArrayList<>();

        for (Lesson busyLesson : lessonRepository.findAllConflicting(date, timeSlot.getId(), teacher.getId(),
                room.getId(), groupIds)) {

            if (busyLesson.getId().equals(lessonId)) {
                continue;
            }

            LessonRow busyRow = toRow(busyLesson);

            if (busyLesson.getTeacher().getId().equals(teacher.getId())) {
                conflicts.add(new LessonConflict(LessonConflictKind.TEACHER,
                        busyRow.teacherLastName() + " " + busyRow.teacherFirstName(), busyRow));
            }

            if (busyLesson.getRoom().getId().equals(room.getId())) {
                conflicts.add(new LessonConflict(LessonConflictKind.ROOM,
                        busyRow.building() + ", " + busyRow.roomName(), busyRow));
            }

            List<String> busyGroupNames = new ArrayList<>();

            for (Group busyGroup : busyLesson.getGroups()) {
                if (groupIds.contains(busyGroup.getId())) {
                    busyGroupNames.add(GroupRow.displayName(busyGroup.getFaculty().getShortName(),
                            busyGroup.getName()));
                }
            }

            Collections.sort(busyGroupNames);

            for (String busyGroupName : busyGroupNames) {
                conflicts.add(new LessonConflict(LessonConflictKind.GROUP, busyGroupName, busyRow));
            }

        }

        if (!conflicts.isEmpty()) {
            throw new LessonConflictException(conflicts);
        }

    }

    private Subject findSubject(Long subjectId) {
        return subjectRepository.findById(subjectId)
                .orElseThrow(() -> new EntityNotFoundException("Subject %d not found".formatted(subjectId)));
    }

    private Teacher findTeacher(Long teacherId) {
        return teacherRepository.findById(teacherId)
                .orElseThrow(() -> new EntityNotFoundException("Teacher %d not found".formatted(teacherId)));
    }

    private Room findRoom(Long roomId) {
        return roomRepository.findById(roomId)
                .orElseThrow(() -> new EntityNotFoundException("Room %d not found".formatted(roomId)));
    }

    private TimeSlot findTimeSlot(Long timeSlotId) {
        return timeSlotRepository.findById(timeSlotId)
                .orElseThrow(() -> new EntityNotFoundException("Time slot %d not found".formatted(timeSlotId)));
    }

    private Set<Group> findGroups(Set<Long> groupIds) {

        List<Group> groups = groupRepository.findAllById(groupIds);

        Set<Long> foundGroupIds = groups.stream()
                .map(Group::getId)
                .collect(Collectors.toSet());

        Set<Long> missingGroupIds = groupIds.stream()
                .filter(groupId -> !foundGroupIds.contains(groupId))
                .collect(Collectors.toSet());

        if (!missingGroupIds.isEmpty()) {
            throw new EntityNotFoundException("Groups %s not found".formatted(missingGroupIds));
        }

        return new HashSet<>(groups);

    }

}
