package com.university_cms.service;

import com.university_cms.dto.form.LessonForm;
import com.university_cms.dto.row.GroupRow;
import com.university_cms.dto.row.LessonRow;
import com.university_cms.model.Group;
import com.university_cms.model.Lesson;
import com.university_cms.model.Room;
import com.university_cms.model.TimeSlot;
import com.university_cms.model.User;
import com.university_cms.repository.GroupRepository;
import com.university_cms.repository.LessonRepository;
import com.university_cms.repository.RoomRepository;
import com.university_cms.repository.SubjectRepository;
import com.university_cms.repository.TeacherRepository;
import com.university_cms.repository.TimeSlotRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Basic lesson CRUD. A lesson is not deleted, it is cancelled.
 * Conflict checks and the past-date rule are added with the schedule features.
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

    public LessonService(LessonRepository lessonRepository, SubjectRepository subjectRepository,
                         TeacherRepository teacherRepository, RoomRepository roomRepository,
                         TimeSlotRepository timeSlotRepository, GroupRepository groupRepository) {

        this.lessonRepository   = lessonRepository;
        this.subjectRepository  = subjectRepository;
        this.teacherRepository  = teacherRepository;
        this.roomRepository     = roomRepository;
        this.timeSlotRepository = timeSlotRepository;
        this.groupRepository    = groupRepository;

    }

    public List<Lesson> findAll() {
        return lessonRepository.findAll();
    }

    /**
     * All lessons for the lesson table, sorted by date and pair, with their groups.
     */
    public List<LessonRow> findAllRows() {
        return lessonRepository.findAll(Sort.by("date", "timeSlot.pairNumber")).stream()
                .map(LessonService::toRow)
                .toList();
    }

    /**
     * Turns a lesson into a row of the lesson table. The groups are shown as "FIT-107" and sorted by that name.
     */
    private static LessonRow toRow(Lesson lesson) {

        TimeSlot timeSlot = lesson.getTimeSlot();
        User     teacher  = lesson.getTeacher().getUser();
        Room     room     = lesson.getRoom();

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
    public Lesson create(LessonForm form) {

        Lesson lesson = new Lesson();

        copyFormToEntity(lesson, form);

        return lessonRepository.save(lesson);

    }

    @Transactional
    public Lesson update(Long id, LessonForm form) {

        Lesson lesson = findById(id);

        copyFormToEntity(lesson, form);

        return lesson;

    }

    /** The lesson stays in the history, and its pair becomes free. */
    @Transactional
    public Lesson cancel(Long id) {

        Lesson lesson = findById(id);
        lesson.setCancelled(true);

        return lesson;

    }

    private void copyFormToEntity(Lesson lesson, LessonForm form) {

        lesson.setSubject(subjectRepository.findById(form.getSubjectId())
                .orElseThrow(() -> new EntityNotFoundException("Subject %d not found".formatted(form.getSubjectId()))));

        lesson.setTeacher(teacherRepository.findById(form.getTeacherId())
                .orElseThrow(() -> new EntityNotFoundException("Teacher %d not found".formatted(form.getTeacherId()))));

        lesson.setRoom(roomRepository.findById(form.getRoomId())
                .orElseThrow(() -> new EntityNotFoundException("Room %d not found".formatted(form.getRoomId()))));

        lesson.setTimeSlot(timeSlotRepository.findById(form.getTimeSlotId())
                .orElseThrow(() -> new EntityNotFoundException(
                        "Time slot %d not found".formatted(form.getTimeSlotId()))));

        lesson.setDate(form.getDate());
        lesson.setType(form.getType());
        lesson.setGroups(findGroups(form.getGroupIds()));

    }

    /** All groups are loaded with one query; a missing id is an error, not silently skipped. */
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
