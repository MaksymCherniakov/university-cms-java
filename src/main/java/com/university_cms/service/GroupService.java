package com.university_cms.service;

import com.university_cms.dto.GroupForm;
import com.university_cms.model.Faculty;
import com.university_cms.model.Group;
import com.university_cms.repository.FacultyRepository;
import com.university_cms.repository.GroupRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * There is no update: a group name does not change after creation (rule 13).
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

    public Group findById(Long id) {
        return groupRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Group %d not found".formatted(id)));
    }

    @Transactional
    public Group create(GroupForm form) {

        Faculty faculty = facultyRepository.findById(form.getFacultyId())
                .orElseThrow(() -> new EntityNotFoundException("Faculty %d not found".formatted(form.getFacultyId())));

        Group group = new Group();
        group.setName(form.getName());
        group.setFaculty(faculty);

        return groupRepository.save(group);

    }

    /** Fails with DataIntegrityViolationException if students or lessons still refer to the group (US-52). */
    @Transactional
    public void deleteById(Long id) {
        groupRepository.deleteById(id);
    }

}
