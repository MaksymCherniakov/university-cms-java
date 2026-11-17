package com.university_cms.service.sampledata;

import com.university_cms.model.Group;
import com.university_cms.model.Lesson;
import com.university_cms.model.Room;
import com.university_cms.model.Subject;
import com.university_cms.model.Teacher;
import com.university_cms.model.TimeSlot;
import com.university_cms.model.enums.LessonType;
import com.university_cms.repository.LessonRepository;
import com.university_cms.repository.TimeSlotRepository;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Sample lessons for the current week (Monday to Friday), written by hand like a printed timetable.
 * In one pair of one day every teacher, room and group has at most one lesson, so there are no conflicts.
 */
@Component
@Profile("create-sample-data")
public class LessonSampleData {

    private final TimeSlotRepository timeSlotRepository;
    private final LessonRepository   lessonRepository;

    public LessonSampleData(TimeSlotRepository timeSlotRepository, LessonRepository lessonRepository) {
        this.timeSlotRepository = timeSlotRepository;
        this.lessonRepository   = lessonRepository;
    }

    public List<Lesson> create(LocalDate today, List<Group> groupList, List<Room> roomList, List<Teacher> teacherList,
                               List<Subject> subjectList) {

        Map<Integer, TimeSlot> pairs = timeSlotRepository.findAllOrderedByPairNumber().stream()
            .collect(Collectors.toMap(TimeSlot::getPairNumber, timeSlot -> timeSlot));

        Map<String, Subject> subjects = subjectList.stream()
                .collect(Collectors.toMap(Subject::getCode, subject -> subject));

        Map<String, Teacher> teachers = teacherList.stream()
            .collect(Collectors.toMap(teacher -> teacher.getUser().getLastName(), teacher -> teacher));


        Map<String, Room> rooms = roomList.stream()
            .collect(Collectors.toMap(Room::getName, room -> room));

        Map<String, Group> groups = groupList.stream()
            .collect(Collectors.toMap(
                    group -> group.getFaculty().getShortName() + "-" + group.getName(),
                    group -> group));

        LocalDate monday    = today.with(DayOfWeek.MONDAY);
        LocalDate tuesday   = today.with(DayOfWeek.TUESDAY);
        LocalDate wednesday = today.with(DayOfWeek.WEDNESDAY);
        LocalDate thursday  = today.with(DayOfWeek.THURSDAY);
        LocalDate friday    = today.with(DayOfWeek.FRIDAY);

        List<Lesson> lessons = new ArrayList<>();

        // Monday
        lessons.add(lesson(monday, pairs.get(1), subjects.get("SE-101"), teachers.get("Petrenko"), rooms.get("301"),
                LessonType.LECTURE, Set.of(groups.get("FIT-107"), groups.get("FIT-108"))));
        lessons.add(lesson(monday, pairs.get(1), subjects.get("FIN-101"), teachers.get("Shevchuk"), rooms.get("101"),
                LessonType.LECTURE, Set.of(groups.get("ECO-101"))));
        lessons.add(lesson(monday, pairs.get(2), subjects.get("SE-101"), teachers.get("Kovalenko"), rooms.get("101"),
                LessonType.PRACTICE, Set.of(groups.get("FIT-107"))));
        lessons.add(lesson(monday, pairs.get(2), subjects.get("CS-101"), teachers.get("Melnyk"), rooms.get("102"),
                LessonType.PRACTICE, Set.of(groups.get("FIT-108"))));
        lessons.add(lesson(monday, pairs.get(2), subjects.get("CS-201"), teachers.get("Bondarenko"), rooms.get("201"),
                LessonType.LAB, Set.of(groups.get("FIT-207"))));
        lessons.add(lesson(monday, pairs.get(2), subjects.get("MKT-101"), teachers.get("Kravets"), rooms.get("202"),
                LessonType.PRACTICE, Set.of(groups.get("ECO-201"))));

        // Tuesday
        lessons.add(lesson(tuesday, pairs.get(1), subjects.get("CS-101"), teachers.get("Melnyk"), rooms.get("301"),
                LessonType.LECTURE, Set.of(groups.get("FIT-107"), groups.get("FIT-108"), groups.get("FIT-207"))));
        lessons.add(lesson(tuesday, pairs.get(1), subjects.get("MKT-201"), teachers.get("Kravets"), rooms.get("101"),
                LessonType.LECTURE, Set.of(groups.get("ECO-201"))));
        lessons.add(lesson(tuesday, pairs.get(2), subjects.get("SE-201"), teachers.get("Petrenko"), rooms.get("201"),
                LessonType.LAB, Set.of(groups.get("FIT-207"))));
        lessons.add(lesson(tuesday, pairs.get(2), subjects.get("FIN-201"), teachers.get("Shevchuk"), rooms.get("101"),
                LessonType.PRACTICE, Set.of(groups.get("ECO-101"))));
        lessons.add(lesson(tuesday, pairs.get(3), subjects.get("SE-201"), teachers.get("Kovalenko"), rooms.get("201"),
                LessonType.LAB, Set.of(groups.get("FIT-107"))));

        // Wednesday
        lessons.add(lesson(wednesday, pairs.get(1), subjects.get("FIN-201"), teachers.get("Shevchuk"), rooms.get("301"),
                LessonType.LECTURE, Set.of(groups.get("ECO-101"), groups.get("ECO-201"))));
        lessons.add(lesson(wednesday, pairs.get(1), subjects.get("CS-201"), teachers.get("Bondarenko"),
                rooms.get("102"), LessonType.PRACTICE, Set.of(groups.get("FIT-108"))));
        lessons.add(lesson(wednesday, pairs.get(2), subjects.get("SE-101"), teachers.get("Petrenko"), rooms.get("201"),
                LessonType.LAB, Set.of(groups.get("FIT-107"))));
        lessons.add(lesson(wednesday, pairs.get(2), subjects.get("MKT-101"), teachers.get("Kravets"), rooms.get("202"),
                LessonType.PRACTICE, Set.of(groups.get("ECO-101"))));

        // Thursday
        lessons.add(lesson(thursday, pairs.get(1), subjects.get("SE-201"), teachers.get("Kovalenko"), rooms.get("301"),
                LessonType.LECTURE, Set.of(groups.get("FIT-207"))));
        lessons.add(lesson(thursday, pairs.get(2), subjects.get("CS-101"), teachers.get("Melnyk"), rooms.get("101"),
                LessonType.PRACTICE, Set.of(groups.get("FIT-107"))));
        lessons.add(lesson(thursday, pairs.get(2), subjects.get("FIN-101"), teachers.get("Shevchuk"), rooms.get("102"),
                LessonType.PRACTICE, Set.of(groups.get("ECO-201"))));

        // A cancelled lesson stays in the schedule with the mark "Cancelled".
        Lesson cancelledLab = lesson(thursday, pairs.get(3), subjects.get("CS-201"), teachers.get("Bondarenko"),
                rooms.get("201"), LessonType.LAB, Set.of(groups.get("FIT-108")));
        cancelledLab.setCancelled(true);
        lessons.add(cancelledLab);

        // Friday
        lessons.add(lesson(friday, pairs.get(1), subjects.get("MKT-201"), teachers.get("Kravets"), rooms.get("101"),
                LessonType.PRACTICE, Set.of(groups.get("ECO-101"))));
        lessons.add(lesson(friday, pairs.get(1), subjects.get("SE-101"), teachers.get("Petrenko"), rooms.get("102"),
                LessonType.PRACTICE, Set.of(groups.get("FIT-207"))));
        lessons.add(lesson(friday, pairs.get(2), subjects.get("CS-201"), teachers.get("Bondarenko"), rooms.get("301"),
                LessonType.LECTURE, Set.of(groups.get("FIT-107"), groups.get("FIT-108"))));

        lessonRepository.saveAll(lessons);

        return lessons;

    }

    private static Lesson lesson(LocalDate date, TimeSlot pair, Subject subject, Teacher teacher, Room room,
                                 LessonType type, Set<Group> groups) {

        Lesson lesson = new Lesson();
        lesson.setDate(date);
        lesson.setTimeSlot(pair);
        lesson.setSubject(subject);
        lesson.setTeacher(teacher);
        lesson.setRoom(room);
        lesson.setType(type);
        lesson.setGroups(new HashSet<>(groups));

        return lesson;

    }

}
