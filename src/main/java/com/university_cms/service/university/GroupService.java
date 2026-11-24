package com.university_cms.service.university;

import com.university_cms.config.security.CanCreateGroup;
import com.university_cms.dto.form.university.GroupForm;
import com.university_cms.dto.row.university.GroupRow;
import com.university_cms.dto.row.university.StudentRow;
import com.university_cms.dto.row.university.SubjectRow;
import com.university_cms.dto.view.university.GroupDetails;
import com.university_cms.exception.university.GroupNameTakenException;
import com.university_cms.model.university.Faculty;
import com.university_cms.model.university.Group;
import com.university_cms.repository.university.FacultyRepository;
import com.university_cms.repository.university.GroupRepository;
import com.university_cms.repository.university.StudentRepository;
import com.university_cms.repository.university.SubjectRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * There is no update: a group name does not change after creation.
 */
@Service
@Transactional(readOnly = true)
public class GroupService {

    private final GroupRepository   groupRepository;
    private final FacultyRepository facultyRepository;
    private final StudentRepository studentRepository;
    private final SubjectRepository subjectRepository;

    public GroupService(GroupRepository groupRepository, FacultyRepository facultyRepository,
                        StudentRepository studentRepository, SubjectRepository subjectRepository) {
        this.groupRepository    = groupRepository;
        this.facultyRepository  = facultyRepository;
        this.studentRepository  = studentRepository;
        this.subjectRepository  = subjectRepository;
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

        return new GroupRow(group.getId(), faculty.getShortName(), group.getName(), faculty.getName(),
                (long) group.getStudents().size());

    }

    /**
     * The group page: three queries, whatever the number of students and lessons (the group with its faculty, the
     * students with their users, the subjects with their departments).
     */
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

        Faculty faculty = facultyRepository.findById(form.getFacultyId())
                .orElseThrow(() -> new EntityNotFoundException("Faculty %d not found".formatted(form.getFacultyId())));

        if (groupRepository.existsByFacultyIdAndName(faculty.getId(), form.getName())) {
            throw new GroupNameTakenException(faculty.getId(), form.getName());
        }

        Group group = new Group(form.getName(), faculty);

        return groupRepository.save(group);

    }

    @Transactional
    public void deleteById(Long id) {
        groupRepository.deleteById(id);
    }

}
