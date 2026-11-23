package com.university_cms.service.schedule;

import com.university_cms.dto.form.schedule.LessonForm;
import com.university_cms.dto.row.schedule.LessonRow;
import com.university_cms.dto.row.university.GroupRow;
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
    private final LessonMapper          lessonMapper;

    public LessonService(LessonRepository lessonRepository, SubjectRepository subjectRepository,
                         TeacherRepository teacherRepository, RoomRepository roomRepository,
                         TimeSlotRepository timeSlotRepository, GroupRepository groupRepository,
                         LessonMapper lessonMapper) {

        this.lessonRepository   = lessonRepository;
        this.subjectRepository  = subjectRepository;
        this.teacherRepository  = teacherRepository;
        this.roomRepository     = roomRepository;
        this.timeSlotRepository = timeSlotRepository;
        this.groupRepository    = groupRepository;
        this.lessonMapper       = lessonMapper;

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

        Lesson lesson = new Lesson(findSubject(form.getSubjectId()), findTeacher(form.getTeacherId()),
                findRoom(form.getRoomId()), findTimeSlot(form.getTimeSlotId()), form.getDate(), form.getType(),
                findGroups(form.getGroupIds()));

        return lessonRepository.save(lesson);

    }

    @Transactional
    public Lesson update(Long id, LessonForm form) {

        Lesson lesson = findById(id);

        lessonMapper.update(form, findSubject(form.getSubjectId()), findTeacher(form.getTeacherId()),
                findRoom(form.getRoomId()), findTimeSlot(form.getTimeSlotId()), findGroups(form.getGroupIds()), lesson);

        return lesson;

    }

    /** The lesson stays in the history, and its pair becomes free. */
    @Transactional
    public Lesson cancel(Long id) {

        Lesson lesson = findById(id);
        lesson.setCancelled(true);

        return lesson;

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
