package com.university_cms.service.university;

import com.university_cms.dto.form.university.GroupForm;
import com.university_cms.exception.university.GroupNameTakenException;
import com.university_cms.model.university.Faculty;
import com.university_cms.model.university.Group;
import com.university_cms.service.mapper.university.GroupMapperImpl;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Checks on the real PostgreSQL that the error of the unique name of a group is converted by the service: the service
 * does not ask the database before saving, so only the database can tell that the name is taken. Every test runs in
 * a transaction that is rolled back at the end.
 * <p>
 * The test data: two groups of one faculty and a second faculty without groups. JUnit creates a new instance of the
 * class for every test, so the fields below are new objects in every test.
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({GroupService.class, GroupMapperImpl.class})
class GroupServiceDatabaseTest {

    private final Faculty faculty      = new Faculty("Test faculty", "TST");
    private final Faculty otherFaculty = new Faculty("Other faculty", "OTH");

    private final Group group107 = new Group("107", faculty);
    private final Group group207 = new Group("207", faculty);

    @Autowired
    private GroupService groupService;

    @Autowired
    private EntityManager entityManager;

    @BeforeEach
    void saveTestData() {

        entityManager.persist(faculty);
        entityManager.persist(otherFaculty);
        entityManager.persist(group107);
        entityManager.persist(group207);

    }

    @Test
    void create_shouldThrowGroupNameTakenException_whenFacultyAlreadyHasGroupWithThisName() {

        GroupForm form = groupForm(group107.getName(), faculty);

        assertThatThrownBy(() -> groupService.create(form))
                .isInstanceOf(GroupNameTakenException.class);

    }

    @Test
    void create_shouldSaveGroup_whenOnlyAnotherFacultyHasGroupWithThisName() {

        GroupForm form = groupForm(group107.getName(), otherFaculty);

        Group createdGroup = groupService.create(form);

        assertThat(createdGroup.getId()).isNotNull();
        assertThat(createdGroup.getFaculty()).isEqualTo(otherFaculty);

    }

    @Test
    void update_shouldThrowGroupNameTakenException_whenGroupIsRenamedToNameOfAnotherGroupOfFaculty() {

        Long groupId = group207.getId();
        GroupForm form = groupForm(group107.getName(), faculty);

        assertThatThrownBy(() -> groupService.update(groupId, form))
                .isInstanceOf(GroupNameTakenException.class);

    }

    @Test
    void update_shouldSaveGroup_whenFormKeepsTheOwnNameOfGroup() {

        Long groupId = group107.getId();
        GroupForm form = groupForm(group107.getName(), faculty);

        assertThatCode(() -> groupService.update(groupId, form)).doesNotThrowAnyException();

    }

    @Test
    void update_shouldSaveGroup_whenGroupIsMovedToFacultyWhereNameIsFree() {

        Long groupId = group107.getId();
        GroupForm form = groupForm(group107.getName(), otherFaculty);

        Group updatedGroup = groupService.update(groupId, form);

        assertThat(updatedGroup.getFaculty()).isEqualTo(otherFaculty);

    }

    private static GroupForm groupForm(String name, Faculty faculty) {

        GroupForm form = new GroupForm();
        form.setName(name);
        form.setFacultyId(faculty.getId());

        return form;

    }

}
