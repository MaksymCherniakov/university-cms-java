package com.university_cms.service.schedule;

import com.university_cms.dto.form.schedule.LessonForm;
import com.university_cms.dto.row.schedule.LessonManageRow;
import com.university_cms.dto.row.schedule.LessonRow;
import com.university_cms.dto.view.schedule.LessonConflict;
import com.university_cms.dto.view.schedule.LessonConflictKind;
import com.university_cms.exception.schedule.LessonCancelledException;
import com.university_cms.exception.schedule.LessonConflictException;
import com.university_cms.exception.schedule.LessonDateInPastException;
import com.university_cms.exception.schedule.LessonInPastException;
import com.university_cms.exception.schedule.LessonNotOwnedException;
import com.university_cms.exception.schedule.TeacherInactiveException;
import com.university_cms.model.enums.LessonType;
import com.university_cms.model.schedule.Lesson;
import com.university_cms.model.schedule.Room;
import com.university_cms.model.schedule.TimeSlot;
import com.university_cms.model.university.Department;
import com.university_cms.model.university.Faculty;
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
import com.university_cms.service.mapper.schedule.LessonMapperImpl;
import com.university_cms.service.mapper.schedule.LessonMapper;
import com.university_cms.service.time.CurrentDate;
import com.university_cms.service.user.CurrentUser;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.temporal.TemporalAdjusters;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.TimeZone;

import static com.university_cms.security.TestCurrentUsers.currentUser;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LessonServiceTest {

    private static final Long LESSON_ID = 1L;

    private static final String FACULTY_SHORT_NAME = "FIT";

    private static final Long SUBJECT_ID   = 10L;
    private static final Long TEACHER_ID   = 20L;
    private static final Long ROOM_ID      = 30L;
    private static final Long TIME_SLOT_ID = 40L;

    private static final Long OTHER_TEACHER_ID      = 21L;
    private static final Long OTHER_TEACHER_USER_ID = 22L;
    private static final Long OTHER_ROOM_ID    = 31L;
    private static final Long OTHER_LESSON_ID  = 2L;

    private static final Long FIRST_GROUP_ID  = 1L;
    private static final Long SECOND_GROUP_ID = 2L;
    private static final Long NEXT_GROUP_ID   = 3L;

    private static final String FIRST_GROUP_NAME  = "107";
    private static final String SECOND_GROUP_NAME = "108";
    private static final String NEXT_GROUP_NAME   = "207";

    private static final ZoneId EARLIEST_ZONE = ZoneId.of("Pacific/Pago_Pago");
    private static final ZoneId LATEST_ZONE   = ZoneId.of("Pacific/Kiritimati");

    private static final LocalDate  TODAY       = LocalDate.now();
    private static final LocalDate  PAST_DATE   = TODAY.minusDays(1);
    private static final LocalDate  LESSON_DATE = TODAY.plusDays(7);
    private static final LessonType LESSON_TYPE = LessonType.LECTURE;

    @Mock
    private LessonRepository lessonRepository;

    @Mock
    private SubjectRepository subjectRepository;

    @Mock
    private TeacherRepository teacherRepository;

    @Mock
    private RoomRepository roomRepository;

    @Mock
    private TimeSlotRepository timeSlotRepository;

    @Mock
    private GroupRepository groupRepository;

    @Spy
    private LessonMapper lessonMapper = new LessonMapperImpl();

    @Spy
    private CurrentDate currentDate = new CurrentDate();

    @InjectMocks
    private LessonService lessonService;

    private final Faculty    faculty    = new Faculty("Faculty of IT", FACULTY_SHORT_NAME);
    private final Department department = new Department("Software Engineering", faculty);
    private final Subject    subject    = new Subject("Databases", "DB101", department);
    private final Teacher    teacher    = new Teacher(new User("Ivan", "Petrenko", "ivan.petrenko@test.example", "hash", new HashSet<>()), department);
    private final Room       room       = new Room("Main", "301", 30);
    private final TimeSlot   timeSlot   = new TimeSlot(1, LocalTime.of(8, 30), LocalTime.of(10, 0), 15);

    private final Teacher otherTeacher = new Teacher(
            new User("Olha", "Kovalenko", "olha.kovalenko@test.example", "hash", new HashSet<>()), department);
    private final Room    otherRoom    = new Room("Main", "302", 25);

    private final Group group107 = group(FIRST_GROUP_ID, FIRST_GROUP_NAME);
    private final Group group108 = group(SECOND_GROUP_ID, SECOND_GROUP_NAME);
    private final Group group207 = group(NEXT_GROUP_ID, NEXT_GROUP_NAME);

    private final String group107Name = FACULTY_SHORT_NAME + "-" + group107.getName();
    private final String group108Name = FACULTY_SHORT_NAME + "-" + group108.getName();

    private final Lesson sameTeacherLesson = new Lesson(subject, teacher, otherRoom, timeSlot, LESSON_DATE,
            LessonType.PRACTICE, new HashSet<>(Set.of(group207)));
    private final Lesson sameRoomLesson    = new Lesson(subject, otherTeacher, room, timeSlot, LESSON_DATE,
            LessonType.PRACTICE, new HashSet<>(Set.of(group207)));
    private final Lesson sameGroupLesson   = new Lesson(subject, otherTeacher, otherRoom, timeSlot, LESSON_DATE,
            LessonType.PRACTICE, new HashSet<>(Set.of(group107, group207)));

    private final Lesson editedLesson = new Lesson(subject, teacher, room, timeSlot, LESSON_DATE, LESSON_TYPE,
            new HashSet<>(Set.of(group107)));

    private final Lesson twoGroupsLesson = new Lesson(subject, teacher, room, timeSlot, LESSON_DATE, LESSON_TYPE,
            new HashSet<>(Set.of(group108, group107)));
    private final LessonManageRow twoGroupsRow = new LessonManageRow(
            new LessonRow(twoGroupsLesson.getId(), LESSON_DATE, timeSlot.getPairNumber(), timeSlot.getStartTime(),
                    timeSlot.getEndTime(), subject.getName(), LESSON_TYPE, teacher.getUser().getFirstName(),
                    teacher.getUser().getLastName(), room.getBuilding(), room.getName(), false,
                    List.of(group107Name, group108Name)),
            true, SUBJECT_ID, TEACHER_ID, ROOM_ID, TIME_SLOT_ID, List.of(FIRST_GROUP_ID, SECOND_GROUP_ID));

    private final Lesson pastLesson      = new Lesson(subject, teacher, room, timeSlot, PAST_DATE, LESSON_TYPE,
            new HashSet<>(Set.of(group107)));
    private final Lesson todayLesson     = new Lesson(subject, teacher, room, timeSlot, TODAY, LESSON_TYPE,
            new HashSet<>(Set.of(group107)));
    private final Lesson earliestZoneTodayLesson = new Lesson(subject, teacher, room, timeSlot,
            LocalDate.now(EARLIEST_ZONE), LESSON_TYPE, new HashSet<>(Set.of(group107)));
    private final Lesson cancelledLesson = new Lesson(subject, teacher, room, timeSlot, LESSON_DATE, LESSON_TYPE,
            new HashSet<>(Set.of(group107)));

    private final CurrentUser staff = currentUser("staff@test.example", "STAFF");
    private final CurrentUser admin = currentUser("admin@test.example", "ADMIN");
    private final CurrentUser owner = currentUser("owner@test.example", "OWNER");

    private final CurrentUser teacherUser = currentUser(teacher.getUser().getEmail(), "TEACHER");

    private final String teacherName = teacher.getUser().getLastName() + " " + teacher.getUser().getFirstName();
    private final String roomName    = room.getBuilding() + ", " + room.getName();

    @AfterEach
    void resetTimeZone() {
        LocaleContextHolder.resetLocaleContext();
    }

    @BeforeEach
    void setGeneratedIds() {

        ReflectionTestUtils.setField(subject        , "id", SUBJECT_ID);
        ReflectionTestUtils.setField(teacher        , "id", TEACHER_ID);
        ReflectionTestUtils.setField(otherTeacher   , "id", OTHER_TEACHER_ID);
        ReflectionTestUtils.setField(teacher.getUser()     , "id", teacherUser.getId());
        ReflectionTestUtils.setField(otherTeacher.getUser(), "id", OTHER_TEACHER_USER_ID);
        ReflectionTestUtils.setField(room           , "id", ROOM_ID);
        ReflectionTestUtils.setField(otherRoom      , "id", OTHER_ROOM_ID);
        ReflectionTestUtils.setField(timeSlot       , "id", TIME_SLOT_ID);

        ReflectionTestUtils.setField(sameTeacherLesson  , "id", OTHER_LESSON_ID);
        ReflectionTestUtils.setField(sameRoomLesson     , "id", OTHER_LESSON_ID);
        ReflectionTestUtils.setField(sameGroupLesson    , "id", OTHER_LESSON_ID);
        ReflectionTestUtils.setField(editedLesson       , "id", LESSON_ID);
        ReflectionTestUtils.setField(pastLesson         , "id", LESSON_ID);
        ReflectionTestUtils.setField(todayLesson        , "id", LESSON_ID);
        ReflectionTestUtils.setField(earliestZoneTodayLesson, "id", LESSON_ID);
        ReflectionTestUtils.setField(cancelledLesson    , "id", LESSON_ID);

        cancelledLesson.setCancelled(true);

    }

    @Test
    void findManageRows_shouldTakeColumnsSortedGroupNamesAndIdsOfLinkedRecords_whenLessonIsForTwoGroups() {

        when(lessonRepository.findAllInPeriod(LESSON_DATE, LESSON_DATE)).thenReturn(List.of(twoGroupsLesson));

        assertThat(lessonService.findManageRows(LESSON_DATE, ScheduleView.DAY, staff))
                .containsExactly(twoGroupsRow);

    }

    @Test
    void findManageRows_shouldAskForWholeMonth_whenViewIsMonth() {

        when(lessonRepository.findAllInPeriod(LESSON_DATE.withDayOfMonth(1),
                LESSON_DATE.with(TemporalAdjusters.lastDayOfMonth()))).thenReturn(List.of(editedLesson));

        assertThat(lessonService.findManageRows(LESSON_DATE, ScheduleView.MONTH, staff)).hasSize(1);

    }

    @Test
    void findManageRows_shouldAllowChange_whenLessonIsCancelledAndNotPast() {

        when(lessonRepository.findAllInPeriod(LESSON_DATE, LESSON_DATE)).thenReturn(List.of(cancelledLesson));

        assertThat(lessonService.findManageRows(LESSON_DATE, ScheduleView.DAY, staff))
                .extracting(LessonManageRow::canChange)
                .containsExactly(true);

    }

    @Test
    void findManageRows_shouldNotAllowChange_whenLessonIsPastAndUserIsStaff() {

        when(lessonRepository.findAllInPeriod(PAST_DATE, PAST_DATE)).thenReturn(List.of(pastLesson));

        assertThat(lessonService.findManageRows(PAST_DATE, ScheduleView.DAY, staff))
                .extracting(LessonManageRow::canChange)
                .containsExactly(false);

    }

    @Test
    void findManageRows_shouldAllowChange_whenLessonIsPastAndUserIsAdmin() {

        when(lessonRepository.findAllInPeriod(PAST_DATE, PAST_DATE)).thenReturn(List.of(pastLesson));

        assertThat(lessonService.findManageRows(PAST_DATE, ScheduleView.DAY, admin))
                .extracting(LessonManageRow::canChange)
                .containsExactly(true);

    }

    @Test
    void findManageRows_shouldAllowChange_whenLessonIsTodayAndUserIsStaff() {

        when(lessonRepository.findAllInPeriod(TODAY, TODAY)).thenReturn(List.of(todayLesson));

        assertThat(lessonService.findManageRows(TODAY, ScheduleView.DAY, staff))
                .extracting(LessonManageRow::canChange)
                .containsExactly(true);

    }

    @Test
    void create_shouldSaveLessonWithAllLinks_whenAllReferencedRecordsExist() {

        Group firstGroup  = group(FIRST_GROUP_ID, FIRST_GROUP_NAME);
        Group secondGroup = group(SECOND_GROUP_ID, SECOND_GROUP_NAME);

        mockReferencedRecords();

        when(groupRepository.findAllById(Set.of(FIRST_GROUP_ID, SECOND_GROUP_ID)))
                .thenReturn(List.of(firstGroup, secondGroup));
        when(lessonRepository.save(any(Lesson.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Lesson lesson = lessonService.create(lessonForm(Set.of(FIRST_GROUP_ID, SECOND_GROUP_ID)), staff);

        assertThat(lesson.getSubject()).isSameAs(subject);
        assertThat(lesson.getTeacher()).isSameAs(teacher);
        assertThat(lesson.getRoom()).isSameAs(room);
        assertThat(lesson.getTimeSlot()).isSameAs(timeSlot);
        assertThat(lesson.getDate()).isEqualTo(LESSON_DATE);
        assertThat(lesson.getType()).isEqualTo(LESSON_TYPE);
        assertThat(lesson.isCancelled()).isFalse();
        assertThat(lesson.getGroups())
                .extracting(Group::getName)
                .containsExactlyInAnyOrder(FIRST_GROUP_NAME, SECOND_GROUP_NAME);

    }

    @Test
    void create_shouldThrowEntityNotFoundExceptionAndSaveNothing_whenOneOfTheGroupsDoesNotExist() {

        mockReferencedRecords();
        when(groupRepository.findAllById(Set.of(FIRST_GROUP_ID, SECOND_GROUP_ID)))
                .thenReturn(List.of(group(FIRST_GROUP_ID, FIRST_GROUP_NAME)));

        LessonForm form = lessonForm(Set.of(FIRST_GROUP_ID, SECOND_GROUP_ID));

        assertThatThrownBy(() -> lessonService.create(form, staff))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessage("Groups [%d] not found".formatted(SECOND_GROUP_ID));

        verify(lessonRepository, never()).save(any());

    }

    @Test
    void create_shouldThrowEntityNotFoundExceptionAndSaveNothing_whenTeacherDoesNotExist() {

        when(subjectRepository.findById(SUBJECT_ID)).thenReturn(Optional.of(subject));
        when(teacherRepository.findById(TEACHER_ID)).thenReturn(Optional.empty());

        LessonForm form = lessonForm(Set.of(FIRST_GROUP_ID));

        assertThatThrownBy(() -> lessonService.create(form, staff))
                .isInstanceOf(EntityNotFoundException.class);

        verify(lessonRepository, never()).save(any());

    }

    @Test
    void cancel_shouldMarkLessonAsCancelled_whenLessonExists() {

        Lesson lesson = lesson(new HashSet<>());

        when(lessonRepository.findById(LESSON_ID)).thenReturn(Optional.of(lesson));

        Lesson cancelledLesson = lessonService.cancel(LESSON_ID, staff);

        assertThat(cancelledLesson.isCancelled()).isTrue();

    }

    @Test
    void cancel_shouldThrowEntityNotFoundException_whenLessonDoesNotExist() {

        when(lessonRepository.findById(LESSON_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> lessonService.cancel(LESSON_ID, staff))
                .isInstanceOf(EntityNotFoundException.class);

    }

    @Test
    void update_shouldReplaceGroupsOfTheLesson_whenOtherGroupsAreGiven() {

        Lesson lesson = lesson(new HashSet<>(Set.of(group(FIRST_GROUP_ID, FIRST_GROUP_NAME))));

        Group nextGroup = group(NEXT_GROUP_ID, NEXT_GROUP_NAME);

        when(lessonRepository.findById(LESSON_ID)).thenReturn(Optional.of(lesson));
        mockReferencedRecords();
        when(groupRepository.findAllById(Set.of(NEXT_GROUP_ID))).thenReturn(List.of(nextGroup));

        Lesson updatedLesson = lessonService.update(LESSON_ID, lessonForm(Set.of(NEXT_GROUP_ID)), staff);

        assertThat(updatedLesson.getGroups()).containsExactly(nextGroup);

    }

    @Test
    void create_shouldThrowLessonConflictExceptionAndSaveNothing_whenTeacherIsBusy() {

        mockReferencedRecords();
        mockBusyLessons(LESSON_DATE, sameTeacherLesson);

        LessonForm form = lessonForm(Set.of(FIRST_GROUP_ID));

        assertThatThrownBy(() -> lessonService.create(form, staff))
                .isInstanceOfSatisfying(LessonConflictException.class, exception ->
                        assertThat(exception.getConflicts())
                                .extracting(LessonConflict::kind, LessonConflict::busyName)
                                .containsExactly(tuple(LessonConflictKind.TEACHER, teacherName)));

        verify(lessonRepository, never()).save(any());

    }

    @Test
    void create_shouldThrowLessonConflictExceptionAndSaveNothing_whenRoomIsBusy() {

        mockReferencedRecords();
        mockBusyLessons(LESSON_DATE, sameRoomLesson);

        LessonForm form = lessonForm(Set.of(FIRST_GROUP_ID));

        assertThatThrownBy(() -> lessonService.create(form, staff))
                .isInstanceOfSatisfying(LessonConflictException.class, exception ->
                        assertThat(exception.getConflicts())
                                .extracting(LessonConflict::kind, LessonConflict::busyName)
                                .containsExactly(tuple(LessonConflictKind.ROOM, roomName)));

        verify(lessonRepository, never()).save(any());

    }

    @Test
    void create_shouldThrowLessonConflictExceptionAndSaveNothing_whenGroupIsBusy() {

        mockReferencedRecords();
        mockBusyLessons(LESSON_DATE, sameGroupLesson);

        LessonForm form = lessonForm(Set.of(FIRST_GROUP_ID));

        assertThatThrownBy(() -> lessonService.create(form, staff))
                .isInstanceOfSatisfying(LessonConflictException.class, exception ->
                        assertThat(exception.getConflicts())
                                .extracting(LessonConflict::kind, LessonConflict::busyName)
                                .containsExactly(tuple(LessonConflictKind.GROUP, group107Name)));

        verify(lessonRepository, never()).save(any());

    }

    @Test
    void update_shouldNotCountLessonItselfAsConflict_whenOnlyTheLessonItselfIsFound() {

        when(lessonRepository.findById(LESSON_ID)).thenReturn(Optional.of(editedLesson));
        mockReferencedRecords();
        mockBusyLessons(LESSON_DATE, editedLesson);

        Lesson updatedLesson = lessonService.update(LESSON_ID, lessonForm(Set.of(FIRST_GROUP_ID)), staff);

        assertThat(updatedLesson).isSameAs(editedLesson);

    }

    @Test
    void update_shouldThrowLessonConflictExceptionAndChangeNothing_whenOtherLessonIsBusy() {

        when(lessonRepository.findById(LESSON_ID)).thenReturn(Optional.of(editedLesson));
        mockReferencedRecords();
        mockBusyLessons(LESSON_DATE, sameTeacherLesson);

        LessonForm form = lessonForm(Set.of(FIRST_GROUP_ID));

        assertThatThrownBy(() -> lessonService.update(LESSON_ID, form, staff))
                .isInstanceOf(LessonConflictException.class);

        verify(lessonMapper, never()).update(any(), any(), any(), any(), any(), any(), any());

    }

    @Test
    void create_shouldThrowLessonDateInPastExceptionAndSaveNothing_whenStaffUsesPastDate() {

        LessonForm form = lessonForm(Set.of(FIRST_GROUP_ID));
        form.setDate(PAST_DATE);

        assertThatThrownBy(() -> lessonService.create(form, staff))
                .isInstanceOf(LessonDateInPastException.class);

        verify(lessonRepository, never()).save(any());

    }

    @Test
    void create_shouldSaveLesson_whenStaffUsesTodayEvenIfTimeHasGone() {

        mockReferencedRecords();
        mockBusyLessons(TODAY);
        when(lessonRepository.save(any(Lesson.class))).thenAnswer(invocation -> invocation.getArgument(0));

        LessonForm form = lessonForm(Set.of(FIRST_GROUP_ID));
        form.setDate(TODAY);

        assertThat(lessonService.create(form, staff).getDate()).isEqualTo(TODAY);

    }

    @ParameterizedTest
    @ValueSource(strings = {"ADMIN", "OWNER"})
    void create_shouldSaveLesson_whenAdminOrOwnerUsesPastDate(String role) {

        mockReferencedRecords();
        mockBusyLessons(PAST_DATE);
        when(lessonRepository.save(any(Lesson.class))).thenAnswer(invocation -> invocation.getArgument(0));

        LessonForm form = lessonForm(Set.of(FIRST_GROUP_ID));
        form.setDate(PAST_DATE);

        assertThat(lessonService.create(form, currentUser("user@test.example", role)).getDate())
                .isEqualTo(PAST_DATE);

    }

    @Test
    void update_shouldThrowLessonInPastExceptionAndChangeNothing_whenStaffChangesPastLesson() {

        when(lessonRepository.findById(LESSON_ID)).thenReturn(Optional.of(pastLesson));

        LessonForm form = lessonForm(Set.of(FIRST_GROUP_ID));

        assertThatThrownBy(() -> lessonService.update(LESSON_ID, form, staff))
                .isInstanceOf(LessonInPastException.class);

        verify(lessonMapper, never()).update(any(), any(), any(), any(), any(), any(), any());

    }

    @Test
    void update_shouldThrowLessonDateInPastExceptionAndChangeNothing_whenStaffMovesLessonToPastDate() {

        when(lessonRepository.findById(LESSON_ID)).thenReturn(Optional.of(editedLesson));

        LessonForm form = lessonForm(Set.of(FIRST_GROUP_ID));
        form.setDate(PAST_DATE);

        assertThatThrownBy(() -> lessonService.update(LESSON_ID, form, staff))
                .isInstanceOf(LessonDateInPastException.class);

        verify(lessonMapper, never()).update(any(), any(), any(), any(), any(), any(), any());

    }

    @Test
    void update_shouldSaveChanges_whenStaffChangesTodayLesson() {

        when(lessonRepository.findById(LESSON_ID)).thenReturn(Optional.of(todayLesson));
        mockReferencedRecords();
        mockBusyLessons(LESSON_DATE);

        Lesson updatedLesson = lessonService.update(LESSON_ID, lessonForm(Set.of(FIRST_GROUP_ID)), staff);

        assertThat(updatedLesson.getDate()).isEqualTo(LESSON_DATE);

    }

    @ParameterizedTest
    @ValueSource(strings = {"ADMIN", "OWNER"})
    void update_shouldSaveChanges_whenAdminOrOwnerChangesPastLesson(String role) {

        when(lessonRepository.findById(LESSON_ID)).thenReturn(Optional.of(pastLesson));
        mockReferencedRecords();
        mockBusyLessons(LESSON_DATE);

        Lesson updatedLesson = lessonService.update(LESSON_ID, lessonForm(Set.of(FIRST_GROUP_ID)),
                currentUser("user@test.example", role));

        assertThat(updatedLesson.getDate()).isEqualTo(LESSON_DATE);

    }

    @Test
    void update_shouldThrowLessonCancelledExceptionAndChangeNothing_whenLessonIsCancelled() {

        when(lessonRepository.findById(LESSON_ID)).thenReturn(Optional.of(cancelledLesson));

        LessonForm form = lessonForm(Set.of(FIRST_GROUP_ID));

        assertThatThrownBy(() -> lessonService.update(LESSON_ID, form, admin))
                .isInstanceOf(LessonCancelledException.class);

        verify(lessonMapper, never()).update(any(), any(), any(), any(), any(), any(), any());

    }

    @Test
    void cancel_shouldThrowLessonInPastExceptionAndKeepLesson_whenStaffCancelsPastLesson() {

        when(lessonRepository.findById(LESSON_ID)).thenReturn(Optional.of(pastLesson));

        assertThatThrownBy(() -> lessonService.cancel(LESSON_ID, staff))
                .isInstanceOf(LessonInPastException.class);

        assertThat(pastLesson.isCancelled()).isFalse();

    }

    @Test
    void cancel_shouldCancelLesson_whenStaffCancelsTodayLesson() {

        when(lessonRepository.findById(LESSON_ID)).thenReturn(Optional.of(todayLesson));

        assertThat(lessonService.cancel(LESSON_ID, staff).isCancelled()).isTrue();

    }

    @Test
    void cancel_shouldCancelPastLesson_whenAdminCancels() {

        when(lessonRepository.findById(LESSON_ID)).thenReturn(Optional.of(pastLesson));

        assertThat(lessonService.cancel(LESSON_ID, admin).isCancelled()).isTrue();

    }

    @Test
    void cancel_shouldCancelPastLesson_whenOwnerCancels() {

        when(lessonRepository.findById(LESSON_ID)).thenReturn(Optional.of(pastLesson));

        assertThat(lessonService.cancel(LESSON_ID, owner).isCancelled()).isTrue();

    }

    @Test
    void cancel_shouldCancelLesson_whenLessonIsTodayInZoneOfUser() {

        LocaleContextHolder.setTimeZone(TimeZone.getTimeZone(EARLIEST_ZONE));
        when(lessonRepository.findById(LESSON_ID)).thenReturn(Optional.of(earliestZoneTodayLesson));

        assertThat(lessonService.cancel(LESSON_ID, staff).isCancelled()).isTrue();

    }

    @Test
    void cancel_shouldThrowLessonInPastException_whenLessonIsAlreadyYesterdayInZoneOfUser() {

        LocaleContextHolder.setTimeZone(TimeZone.getTimeZone(LATEST_ZONE));
        when(lessonRepository.findById(LESSON_ID)).thenReturn(Optional.of(earliestZoneTodayLesson));

        assertThatThrownBy(() -> lessonService.cancel(LESSON_ID, staff))
                .isInstanceOf(LessonInPastException.class);

        assertThat(earliestZoneTodayLesson.isCancelled()).isFalse();

    }

    @Test
    void cancel_shouldChangeNothing_whenLessonIsAlreadyCancelled() {

        when(lessonRepository.findById(LESSON_ID)).thenReturn(Optional.of(cancelledLesson));

        assertThat(lessonService.cancel(LESSON_ID, staff)).isSameAs(cancelledLesson);
        assertThat(cancelledLesson.isCancelled()).isTrue();

    }

    @Test
    void restore_shouldRestoreLesson_whenItsPairIsStillFree() {

        when(lessonRepository.findById(LESSON_ID)).thenReturn(Optional.of(cancelledLesson));
        mockConflicts(LESSON_DATE);

        assertThat(lessonService.restore(LESSON_ID, staff).isCancelled()).isFalse();

    }

    @Test
    void restore_shouldThrowLessonConflictExceptionAndKeepLessonCancelled_whenTeacherIsBusyNow() {

        when(lessonRepository.findById(LESSON_ID)).thenReturn(Optional.of(cancelledLesson));
        mockConflicts(LESSON_DATE, sameTeacherLesson);

        assertThatThrownBy(() -> lessonService.restore(LESSON_ID, staff))
                .isInstanceOfSatisfying(LessonConflictException.class, exception -> assertThat(exception.getConflicts())
                        .extracting(LessonConflict::kind, LessonConflict::busyName)
                        .containsExactly(tuple(LessonConflictKind.TEACHER, teacherName)));

        assertThat(cancelledLesson.isCancelled()).isTrue();

    }

    @Test
    void restore_shouldThrowLessonConflictExceptionAndKeepLessonCancelled_whenRoomIsBusyNow() {

        when(lessonRepository.findById(LESSON_ID)).thenReturn(Optional.of(cancelledLesson));
        mockConflicts(LESSON_DATE, sameRoomLesson);

        assertThatThrownBy(() -> lessonService.restore(LESSON_ID, staff))
                .isInstanceOfSatisfying(LessonConflictException.class, exception -> assertThat(exception.getConflicts())
                        .extracting(LessonConflict::kind, LessonConflict::busyName)
                        .containsExactly(tuple(LessonConflictKind.ROOM, roomName)));

        assertThat(cancelledLesson.isCancelled()).isTrue();

    }

    @Test
    void restore_shouldThrowLessonConflictExceptionAndKeepLessonCancelled_whenGroupIsBusyNow() {

        when(lessonRepository.findById(LESSON_ID)).thenReturn(Optional.of(cancelledLesson));
        mockConflicts(LESSON_DATE, sameGroupLesson);

        assertThatThrownBy(() -> lessonService.restore(LESSON_ID, staff))
                .isInstanceOfSatisfying(LessonConflictException.class, exception -> assertThat(exception.getConflicts())
                        .extracting(LessonConflict::kind, LessonConflict::busyName)
                        .containsExactly(tuple(LessonConflictKind.GROUP, group107Name)));

        assertThat(cancelledLesson.isCancelled()).isTrue();

    }

    @Test
    void restore_shouldChangeNothingAndNotCheckConflicts_whenLessonIsNotCancelled() {

        when(lessonRepository.findById(LESSON_ID)).thenReturn(Optional.of(editedLesson));

        assertThat(lessonService.restore(LESSON_ID, staff)).isSameAs(editedLesson);

        verify(lessonRepository, never()).findAllConflicting(any(), any(), any(), any(), any());

    }

    @Test
    void restore_shouldThrowLessonInPastExceptionAndKeepLessonCancelled_whenStaffRestoresPastLesson() {

        pastLesson.setCancelled(true);
        when(lessonRepository.findById(LESSON_ID)).thenReturn(Optional.of(pastLesson));

        assertThatThrownBy(() -> lessonService.restore(LESSON_ID, staff))
                .isInstanceOf(LessonInPastException.class);

        assertThat(pastLesson.isCancelled()).isTrue();

    }

    @ParameterizedTest
    @ValueSource(strings = {"ADMIN", "OWNER"})
    void restore_shouldRestorePastLesson_whenAdminOrOwnerRestores(String role) {

        pastLesson.setCancelled(true);
        when(lessonRepository.findById(LESSON_ID)).thenReturn(Optional.of(pastLesson));
        mockConflicts(PAST_DATE);

        assertThat(lessonService.restore(LESSON_ID, currentUser("user@test.example", role)).isCancelled()).isFalse();

    }

    @Test
    void restore_shouldThrowEntityNotFoundException_whenLessonDoesNotExist() {

        when(lessonRepository.findById(LESSON_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> lessonService.restore(LESSON_ID, staff))
                .isInstanceOf(EntityNotFoundException.class);

    }

    @Test
    void cancelOwn_shouldCancelLesson_whenTeacherCancelsOwnLesson() {

        when(lessonRepository.findById(LESSON_ID)).thenReturn(Optional.of(editedLesson));

        assertThat(lessonService.cancelOwn(LESSON_ID, teacherUser).isCancelled()).isTrue();

    }

    @Test
    void cancelOwn_shouldThrowLessonNotOwnedExceptionAndKeepLesson_whenLessonBelongsToAnotherTeacher() {

        ReflectionTestUtils.setField(sameRoomLesson, "id", LESSON_ID);
        when(lessonRepository.findById(LESSON_ID)).thenReturn(Optional.of(sameRoomLesson));

        assertThatThrownBy(() -> lessonService.cancelOwn(LESSON_ID, teacherUser))
                .isInstanceOf(LessonNotOwnedException.class);

        assertThat(sameRoomLesson.isCancelled()).isFalse();

    }

    @Test
    void cancelOwn_shouldThrowLessonInPastExceptionAndKeepLesson_whenTeacherCancelsPastLesson() {

        when(lessonRepository.findById(LESSON_ID)).thenReturn(Optional.of(pastLesson));

        assertThatThrownBy(() -> lessonService.cancelOwn(LESSON_ID, teacherUser))
                .isInstanceOf(LessonInPastException.class);

        assertThat(pastLesson.isCancelled()).isFalse();

    }

    @Test
    void restoreOwn_shouldRestoreLesson_whenTeacherRestoresOwnLesson() {

        when(lessonRepository.findById(LESSON_ID)).thenReturn(Optional.of(cancelledLesson));
        mockConflicts(LESSON_DATE);

        assertThat(lessonService.restoreOwn(LESSON_ID, teacherUser).isCancelled()).isFalse();

    }

    @Test
    void restoreOwn_shouldThrowLessonNotOwnedExceptionAndKeepLessonCancelled_whenLessonBelongsToAnotherTeacher() {

        ReflectionTestUtils.setField(sameRoomLesson, "id", LESSON_ID);
        sameRoomLesson.setCancelled(true);
        when(lessonRepository.findById(LESSON_ID)).thenReturn(Optional.of(sameRoomLesson));

        assertThatThrownBy(() -> lessonService.restoreOwn(LESSON_ID, teacherUser))
                .isInstanceOf(LessonNotOwnedException.class);

        assertThat(sameRoomLesson.isCancelled()).isTrue();
        verify(lessonRepository, never()).findAllConflicting(any(), any(), any(), any(), any());

    }

    @Test
    void restoreOwn_shouldThrowLessonConflictException_whenOwnPairIsTakenInTheMeantime() {

        when(lessonRepository.findById(LESSON_ID)).thenReturn(Optional.of(cancelledLesson));
        mockConflicts(LESSON_DATE, sameGroupLesson);

        assertThatThrownBy(() -> lessonService.restoreOwn(LESSON_ID, teacherUser))
                .isInstanceOf(LessonConflictException.class);

        assertThat(cancelledLesson.isCancelled()).isTrue();

    }

    @Test
    void create_shouldThrowTeacherInactiveExceptionAndSaveNothing_whenTeacherIsNotActive() {

        otherTeacher.getUser().setActive(false);
        mockReferencedRecordsWithTeacher(otherTeacher);

        LessonForm form = lessonForm(Set.of(FIRST_GROUP_ID));
        form.setTeacherId(OTHER_TEACHER_ID);

        assertThatThrownBy(() -> lessonService.create(form, staff)).isInstanceOf(TeacherInactiveException.class);

        verify(lessonRepository, never()).save(any(Lesson.class));

    }

    @Test
    void update_shouldThrowTeacherInactiveExceptionAndChangeNothing_whenLessonIsGivenToNotActiveTeacher() {

        otherTeacher.getUser().setActive(false);
        when(lessonRepository.findById(LESSON_ID)).thenReturn(Optional.of(editedLesson));
        mockReferencedRecordsWithTeacher(otherTeacher);

        LessonForm form = lessonForm(Set.of(FIRST_GROUP_ID));
        form.setTeacherId(OTHER_TEACHER_ID);

        assertThatThrownBy(() -> lessonService.update(LESSON_ID, form, staff))
                .isInstanceOf(TeacherInactiveException.class);

        verify(lessonMapper, never()).update(any(), any(), any(), any(), any(), any(), any());

    }

    @Test
    void update_shouldSaveChanges_whenTeacherOfTheLessonIsNotActiveAndStaysTheSame() {

        teacher.getUser().setActive(false);
        when(lessonRepository.findById(LESSON_ID)).thenReturn(Optional.of(editedLesson));
        mockReferencedRecords();
        mockBusyLessons(LESSON_DATE);

        assertThat(lessonService.update(LESSON_ID, lessonForm(Set.of(FIRST_GROUP_ID)), staff).getTeacher())
                .isSameAs(teacher);

    }

    private void mockConflicts(LocalDate date, Lesson... busyLessons) {

        when(lessonRepository.findAllConflicting(date, TIME_SLOT_ID, TEACHER_ID, ROOM_ID,
                Set.of(FIRST_GROUP_ID))).thenReturn(List.of(busyLessons));

    }

    private void mockBusyLessons(LocalDate date, Lesson... busyLessons) {

        when(groupRepository.findAllById(Set.of(FIRST_GROUP_ID))).thenReturn(List.of(group107));
        when(lessonRepository.findAllConflicting(date, TIME_SLOT_ID, TEACHER_ID, ROOM_ID,
                Set.of(FIRST_GROUP_ID))).thenReturn(List.of(busyLessons));

    }

    private void mockReferencedRecordsWithTeacher(Teacher chosenTeacher) {

        when(subjectRepository.findById(SUBJECT_ID)).thenReturn(Optional.of(subject));
        when(teacherRepository.findById(chosenTeacher.getId())).thenReturn(Optional.of(chosenTeacher));
        when(roomRepository.findById(ROOM_ID)).thenReturn(Optional.of(room));
        when(timeSlotRepository.findById(TIME_SLOT_ID)).thenReturn(Optional.of(timeSlot));
        when(groupRepository.findAllById(Set.of(FIRST_GROUP_ID))).thenReturn(List.of(group107));

    }

    private void mockReferencedRecords() {

        when(subjectRepository.findById(SUBJECT_ID)).thenReturn(Optional.of(subject));
        when(teacherRepository.findById(TEACHER_ID)).thenReturn(Optional.of(teacher));
        when(roomRepository.findById(ROOM_ID)).thenReturn(Optional.of(room));
        when(timeSlotRepository.findById(TIME_SLOT_ID)).thenReturn(Optional.of(timeSlot));

    }

    private Lesson lesson(Set<Group> groups) {
        return new Lesson(subject, teacher, room, timeSlot, LESSON_DATE, LESSON_TYPE, groups);
    }

    private Group group(Long id, String name) {

        Group group = new Group(name, faculty);
        ReflectionTestUtils.setField(group, "id", id);

        return group;

    }

    private static LessonForm lessonForm(Set<Long> groupIds) {

        LessonForm form = new LessonForm();
        form.setSubjectId(SUBJECT_ID);
        form.setTeacherId(TEACHER_ID);
        form.setRoomId(ROOM_ID);
        form.setTimeSlotId(TIME_SLOT_ID);
        form.setDate(LESSON_DATE);
        form.setType(LESSON_TYPE);
        form.setGroupIds(groupIds);

        return form;

    }

}
