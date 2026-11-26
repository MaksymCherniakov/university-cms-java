package com.university_cms.service.university;

import com.university_cms.dto.row.university.StudentRow;
import com.university_cms.model.university.Group;
import com.university_cms.model.university.Student;
import com.university_cms.model.user.User;
import com.university_cms.repository.university.StudentRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * A student profile is created together with the account (registration), so here it is only read.
 */
@Service
@Transactional(readOnly = true)
public class StudentService {

    public static final String ALL_GROUPS       = "all";
    public static final String WITHOUT_GROUP    = "none";

    public static final int PAGE_SIZE = 20;

    public static final Sort SORT = Sort.by("user.lastName", "user.firstName", "id");

    private final StudentRepository studentRepository;

    public StudentService(StudentRepository studentRepository) {
        this.studentRepository = studentRepository;
    }

    public List<Student> findAll() {
        return studentRepository.findAll();
    }

    public Page<StudentRow> findPage(String groupFilter, int pageNumber) {

        Pageable pageable = PageRequest.of(Math.max(pageNumber, 0), PAGE_SIZE, SORT);

        Page<Student> students;
        if (ALL_GROUPS.equals(groupFilter)) {
            students = studentRepository.findAll(pageable);
        } else if (WITHOUT_GROUP.equals(groupFilter)) {
            students = studentRepository.findPageWithoutGroup(pageable);
        } else {
            students = studentRepository.findPageByGroupId(parseGroupId(groupFilter), pageable);
        }

        return students.map(StudentService::toRow);

    }

    private static Long parseGroupId(String groupFilter) {
        try {
            return Long.valueOf(groupFilter);
        } catch (NumberFormatException _) {
            throw new EntityNotFoundException("Group %s not found".formatted(groupFilter));
        }
    }

    public Student findById(Long id) {
        return studentRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Student %d not found".formatted(id)));
    }

    static StudentRow toRow(Student student) {

        User  user  = student.getUser();
        Group group = student.getGroup();

        Long   groupId          = group == null ? null : group.getId();
        String facultyShortName = group == null ? null : group.getFaculty().getShortName();
        String groupName        = group == null ? null : group.getName();

        return new StudentRow(student.getId(), user.getFirstName(), user.getLastName(), user.getEmail(),
                groupId, facultyShortName, groupName, user.isActive());

    }

}
