package com.university_cms.service.university;

import com.university_cms.config.security.CanCreateGroup;
import com.university_cms.config.security.CanDeleteGroup;
import com.university_cms.config.security.CanManageGroupStudents;
import com.university_cms.config.security.CanUpdateGroup;
import com.university_cms.dto.form.university.GroupForm;
import com.university_cms.dto.row.university.GroupRow;
import com.university_cms.dto.row.university.StudentRow;
import com.university_cms.dto.row.university.SubjectRow;
import com.university_cms.dto.view.university.GroupDetails;
import com.university_cms.exception.university.GroupHasLessonsException;
import com.university_cms.exception.university.GroupHasStudentsException;
import com.university_cms.exception.university.GroupNameTakenException;
import com.university_cms.exception.university.StudentInactiveException;
import com.university_cms.model.university.Faculty;
import com.university_cms.model.university.Group;
import com.university_cms.model.university.Student;
import com.university_cms.repository.schedule.LessonRepository;
import com.university_cms.repository.university.FacultyRepository;
import com.university_cms.repository.university.GroupRepository;
import com.university_cms.repository.university.StudentRepository;
import com.university_cms.repository.university.SubjectRepository;
import com.university_cms.service.mapper.university.GroupMapper;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class GroupService {

    private final GroupRepository   groupRepository;
    private final FacultyRepository facultyRepository;
    private final StudentRepository studentRepository;
    private final SubjectRepository subjectRepository;
    private final LessonRepository  lessonRepository;
    private final GroupMapper       groupMapper;

    public GroupService(GroupRepository groupRepository, FacultyRepository facultyRepository,
                        StudentRepository studentRepository, SubjectRepository subjectRepository,
                        LessonRepository lessonRepository, GroupMapper groupMapper) {
        this.groupRepository    = groupRepository;
        this.facultyRepository  = facultyRepository;
        this.studentRepository  = studentRepository;
        this.subjectRepository  = subjectRepository;
        this.lessonRepository   = lessonRepository;
        this.groupMapper        = groupMapper;
    }

    public List<Group> findAll() {
        return groupRepository.findAll();
    }

    public List<GroupRow> findAllRows() {
        return groupRepository.findAll(Sort.by("faculty.shortName", "name")).stream()
                .map(GroupService::toRow)
                .toList();
    }

    /**
     * Turns a group into a row of the group table. The students are counted from the loaded list of the group.
     */
    private static GroupRow toRow(Group group) {

        Faculty faculty = group.getFaculty();

        return new GroupRow(group.getId(), faculty.getId(), faculty.getShortName(), group.getName(),
                faculty.getName(), (long) group.getStudents().size());

    }

    public GroupDetails findDetails(Long id) {

        Group group = groupRepository.findWithFacultyById(id)
                .orElseThrow(() -> new EntityNotFoundException("Group %d not found".formatted(id)));

        List<StudentRow> students = studentRepository.findAllByGroupIdWithUser(id).stream()
                .map(StudentService::toRow)
                .toList();

        List<SubjectRow> subjects = subjectRepository.findAllByGroupId(id).stream()
                .map(SubjectService::toRow)
                .toList();

        Faculty faculty = group.getFaculty();

        return new GroupDetails(group.getId(), faculty.getShortName(), group.getName(), faculty.getName(),
                students, subjects);

    }

    public Group findById(Long id) {
        return groupRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Group %d not found".formatted(id)));
    }

    @CanCreateGroup
    @Transactional
    public Group create(GroupForm form) {

        Faculty faculty = findFaculty(form.getFacultyId());

        if (groupRepository.existsByFacultyIdAndName(faculty.getId(), form.getName())) {
            throw new GroupNameTakenException(faculty.getId(), form.getName());
        }

        Group group = new Group(form.getName(), faculty);

        return groupRepository.save(group);

    }

    @CanUpdateGroup
    @Transactional
    public Group update(Long id, GroupForm form) {

        Group group = findById(id);
        Faculty faculty = findFaculty(form.getFacultyId());

        if (groupRepository.existsByFacultyIdAndNameAndIdNot(faculty.getId(), form.getName(), id)) {
            throw new GroupNameTakenException(faculty.getId(), form.getName());
        }

        groupMapper.update(form, faculty, group);

        return group;

    }

    @CanManageGroupStudents
    public List<StudentRow> findStudentCandidates(Long groupId) {
        return studentRepository.findAllActiveNotInGroup(groupId).stream()
                .map(StudentService::toRow)
                .toList();
    }

    @CanManageGroupStudents
    @Transactional
    public void addStudent(Long groupId, Long studentId) {

        Group group = findById(groupId);
        Student student = findStudent(studentId);

        if (!student.getUser().isActive()) {
            throw new StudentInactiveException(studentId);
        }

        group.addStudent(student);

    }

    @CanManageGroupStudents
    @Transactional
    public void removeStudent(Long groupId, Long studentId) {

        Group group = findById(groupId);
        Student student = findStudent(studentId);

        if (!group.equals(student.getGroup())) {
            throw new EntityNotFoundException("Student %d is not in group %d".formatted(studentId, groupId));
        }

        group.removeStudent(student);

    }

    private Student findStudent(Long studentId) {
        return studentRepository.findWithUserAndGroupById(studentId)
                .orElseThrow(() -> new EntityNotFoundException("Student %d not found".formatted(studentId)));
    }

    private Faculty findFaculty(Long facultyId) {
        return facultyRepository.findById(facultyId)
                .orElseThrow(() -> new EntityNotFoundException("Faculty %d not found".formatted(facultyId)));
    }

    @CanDeleteGroup
    @Transactional
    public void deleteById(Long id) {

        Group group = findById(id);

        if (lessonRepository.existsByGroupId(id)) {
            throw new GroupHasLessonsException(id);
        }

        if (studentRepository.existsByGroupId(id)) {
            throw new GroupHasStudentsException(id);
        }

        groupRepository.delete(group);

    }

}
