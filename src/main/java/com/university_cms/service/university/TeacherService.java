package com.university_cms.service.university;

import com.university_cms.dto.form.university.TeacherForm;
import com.university_cms.dto.form.user.UserDataForm;
import com.university_cms.dto.row.university.SubjectRow;
import com.university_cms.dto.row.university.TeacherRow;
import com.university_cms.dto.view.university.TeacherWithSubjects;
import com.university_cms.exception.university.TeacherHasLessonsException;
import com.university_cms.exception.university.TeacherHasOtherRolesException;
import com.university_cms.model.enums.RoleName;
import com.university_cms.model.university.Department;
import com.university_cms.model.university.Teacher;
import com.university_cms.model.user.Role;
import com.university_cms.model.user.User;
import com.university_cms.repository.schedule.LessonRepository;
import com.university_cms.repository.university.DepartmentRepository;
import com.university_cms.repository.university.SubjectRepository;
import com.university_cms.repository.university.TeacherRepository;
import com.university_cms.service.user.UserService;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/**
 * A teacher profile is always created together with its account.
 */
@Service
@Transactional(readOnly = true)
public class TeacherService {

    private final TeacherRepository    teacherRepository;
    private final SubjectRepository    subjectRepository;
    private final DepartmentRepository departmentRepository;
    private final LessonRepository     lessonRepository;
    private final UserService          userService;

    public TeacherService(TeacherRepository teacherRepository, SubjectRepository subjectRepository,
                          DepartmentRepository departmentRepository, LessonRepository lessonRepository,
                          UserService userService) {
        this.teacherRepository    = teacherRepository;
        this.subjectRepository    = subjectRepository;
        this.departmentRepository = departmentRepository;
        this.lessonRepository     = lessonRepository;
        this.userService          = userService;
    }

    @Transactional
    public Teacher create(TeacherForm form) {

        Department department = findDepartment(form.getDepartmentId());

        User user = userService.createWithOneTimePassword(form.getFirstName(), form.getLastName(), form.getEmail(),
                RoleName.TEACHER);

        return teacherRepository.save(new Teacher(user, department));

    }

    @Transactional
    public void update(Long id, TeacherForm form) {

        Teacher    teacher    = findById(id);
        Department department = findDepartment(form.getDepartmentId());

        userService.updateData(teacher.getUser().getId(), toUserDataForm(form));
        teacher.setDepartment(department);

    }

    @Transactional
    public void delete(Long id) {

        Teacher teacher = findById(id);
        User    user    = teacher.getUser();

        if (lessonRepository.existsByTeacherId(id)) {
            throw new TeacherHasLessonsException(id);
        }

        for (Role role : user.getRoles()) {
            if (!RoleName.TEACHER.name().equals(role.getName())) {
                throw new TeacherHasOtherRolesException(id);
            }
        }

        teacherRepository.delete(teacher);
        userService.delete(user);

    }

    private static UserDataForm toUserDataForm(TeacherForm form) {

        UserDataForm userDataForm = new UserDataForm();
        userDataForm.setFirstName(form.getFirstName());
        userDataForm.setLastName(form.getLastName());
        userDataForm.setEmail(form.getEmail());

        return userDataForm;

    }

    private Department findDepartment(Long departmentId) {
        return departmentRepository.findById(departmentId)
                .orElseThrow(() -> new EntityNotFoundException("Department %d not found".formatted(departmentId)));
    }

    public List<Teacher> findAll() {
        return teacherRepository.findAll();
    }

    public List<TeacherRow> findAllRows() {
        return teacherRepository.findAll(Sort.by("user.lastName", "user.firstName", "id")).stream()
                .map(TeacherService::toRow)
                .toList();
    }

    public List<TeacherRow> findActiveRows() {
        return teacherRepository.findAllActive().stream()
                .map(TeacherService::toRow)
                .toList();
    }

    private static TeacherRow toRow(Teacher teacher) {

        User user = teacher.getUser();

        Department department = teacher.getDepartment();

        return new TeacherRow(teacher.getId(), user.getFirstName(), user.getLastName(), user.getEmail(),
                department.getId(), department.getName(), user.isActive());

    }

    public TeacherWithSubjects findWithSubjects(Long id) {

        Teacher teacher = teacherRepository.findWithUserAndDepartmentById(id)
                .orElseThrow(() -> new EntityNotFoundException("Teacher %d not found".formatted(id)));

        List<SubjectRow> subjects = subjectRepository.findAllByTeacherId(id).stream()
                .map(SubjectService::toRow)
                .toList();

        User user = teacher.getUser();

        return new TeacherWithSubjects(teacher.getId(), user.getFirstName(), user.getLastName(), user.getEmail(),
                teacher.getDepartment().getName(), user.isActive(), subjects);

    }

    public Optional<List<SubjectRow>> findOwnSubjects(Long userId) {

        Optional<Teacher> teacher = teacherRepository.findByUserId(userId);

        if (teacher.isEmpty()) {
            return Optional.empty();
        }

        return Optional.of(subjectRepository.findAllByTeacherId(teacher.get().getId()).stream()
                .map(SubjectService::toRow)
                .toList());

    }

    public Teacher findById(Long id) {
        return teacherRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Teacher %d not found".formatted(id)));
    }

}
