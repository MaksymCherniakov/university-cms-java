package com.university_cms.service.university;

import com.university_cms.dto.form.university.GroupForm;
import com.university_cms.dto.row.university.GroupRow;
import com.university_cms.model.university.Faculty;
import com.university_cms.model.university.Group;
import com.university_cms.repository.university.FacultyRepository;
import com.university_cms.repository.university.GroupRepository;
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

    public GroupService(GroupRepository groupRepository, FacultyRepository facultyRepository) {
        this.groupRepository    = groupRepository;
        this.facultyRepository  = facultyRepository;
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

    public Group findById(Long id) {
        return groupRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Group %d not found".formatted(id)));
    }

    @Transactional
    public Group create(GroupForm form) {

        Faculty faculty = facultyRepository.findById(form.getFacultyId())
                .orElseThrow(() -> new EntityNotFoundException("Faculty %d not found".formatted(form.getFacultyId())));

        Group group = new Group(form.getName(), faculty);

        return groupRepository.save(group);

    }

    /** Fails with DataIntegrityViolationException if students or lessons still refer to the group. */
    @Transactional
    public void deleteById(Long id) {
        groupRepository.deleteById(id);
    }

}
