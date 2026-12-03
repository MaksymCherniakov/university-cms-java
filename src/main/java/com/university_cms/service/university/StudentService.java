package com.university_cms.service.university;

import com.university_cms.dto.form.university.StudentForm;
import com.university_cms.dto.form.user.RegistrationForm;
import com.university_cms.dto.form.user.UserDataForm;
import com.university_cms.dto.row.university.GroupOption;
import com.university_cms.dto.row.university.GroupRow;
import com.university_cms.dto.row.university.StudentRow;
import com.university_cms.exception.university.StudentHasOtherRolesException;
import com.university_cms.model.enums.RoleName;
import com.university_cms.model.university.Group;
import com.university_cms.model.university.Student;
import com.university_cms.model.user.Role;
import com.university_cms.model.user.User;
import com.university_cms.repository.university.GroupRepository;
import com.university_cms.repository.university.StudentRepository;
import com.university_cms.service.user.UserService;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/**
 * A student profile is always created together with its account.
 */
@Service
@Transactional(readOnly = true)
public class StudentService {

    public static final String ALL_GROUPS       = "all";
    public static final String WITHOUT_GROUP    = "none";

    public static final int PAGE_SIZE = 20;

    public static final Sort SORT = Sort.by("user.lastName", "user.firstName", "id");

    private final StudentRepository studentRepository;
    private final GroupRepository   groupRepository;
    private final UserService       userService;

    public StudentService(StudentRepository studentRepository, GroupRepository groupRepository,
                          UserService userService) {
        this.studentRepository = studentRepository;
        this.groupRepository   = groupRepository;
        this.userService       = userService;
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

    @Transactional
    public Student create(StudentForm form) {

        Group group = form.getGroupId() == null ? null : findGroup(form.getGroupId());

        User user = userService.createWithOneTimePassword(form.getFirstName(), form.getLastName(), form.getEmail(),
                RoleName.STUDENT);

        Student student = new Student(user);

        if (group != null) {
            group.addStudent(student);
        }

        return studentRepository.save(student);

    }

    @Transactional
    public Student register(RegistrationForm form) {

        User user = userService.createWithPassword(form.getFirstName(), form.getLastName(), form.getEmail(),
                form.getPassword(), RoleName.STUDENT);

        return studentRepository.save(new Student(user));

    }

    private Group findGroup(Long groupId) {
        return groupRepository.findById(groupId)
                .orElseThrow(() -> new EntityNotFoundException("Group %d not found".formatted(groupId)));
    }

    @Transactional
    public void update(Long id, StudentForm form) {

        Student student = findById(id);

        userService.updateData(student.getUser().getId(), toUserDataForm(form));

    }

    @Transactional
    public void delete(Long id) {

        Student student = studentRepository.findWithUserAndGroupById(id)
                .orElseThrow(() -> new EntityNotFoundException("Student %d not found".formatted(id)));
        User user = student.getUser();

        for (Role role : user.getRoles()) {
            if (!RoleName.STUDENT.name().equals(role.getName())) {
                throw new StudentHasOtherRolesException(id);
            }
        }

        Group group = student.getGroup();
        if (group != null) {
            group.removeStudent(student);
        }

        studentRepository.delete(student);
        userService.delete(user);

    }

    private static UserDataForm toUserDataForm(StudentForm form) {

        UserDataForm userDataForm = new UserDataForm();
        userDataForm.setFirstName(form.getFirstName());
        userDataForm.setLastName(form.getLastName());
        userDataForm.setEmail(form.getEmail());

        return userDataForm;

    }

    public Optional<GroupOption> findOwnGroup(Long userId) {

        Optional<Student> student = studentRepository.findWithGroupByUserId(userId);

        if (student.isEmpty() || student.get().getGroup() == null) {
            return Optional.empty();
        }

        Group group = student.get().getGroup();

        return Optional.of(new GroupOption(group.getId(),
                GroupRow.displayName(group.getFaculty().getShortName(), group.getName())));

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
