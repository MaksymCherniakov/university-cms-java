package com.university_cms.controller.university;

import com.university_cms.config.SecurityConfig;
import com.university_cms.dto.row.university.GroupOption;
import com.university_cms.dto.row.university.StudentRow;
import com.university_cms.service.university.GroupService;
import com.university_cms.service.university.StudentService;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@WebMvcTest(StudentController.class)
@Import(SecurityConfig.class)
@WithMockUser(roles = "STAFF")
class StudentControllerTest {

    private static final StudentRow SHEVCHENKO = new StudentRow(1L, "Olena", "Shevchenko", "olena.shevchenko@example.com", "FIT", "107", true);
    private static final StudentRow BONDAR     = new StudentRow(2L, "Petro", "Bondar", "petro.bondar@example.com", null, null, true);

    private static final GroupOption FIT_107 = new GroupOption(5L, "FIT-107");

    private static final Pageable FIRST_PAGE  = PageRequest.of(0, 20);
    private static final Pageable SECOND_PAGE = FIRST_PAGE.next();

    private static final Page<StudentRow> ONE_PAGE    = new PageImpl<>(List.of(BONDAR, SHEVCHENKO), FIRST_PAGE, 2);
    private static final Page<StudentRow> MIDDLE_PAGE = new PageImpl<>(List.of(SHEVCHENKO), SECOND_PAGE, 41);
    private static final Page<StudentRow> NO_STUDENTS = new PageImpl<>(List.of(), FIRST_PAGE, 0);

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private StudentService studentService;

    @MockitoBean
    private GroupService groupService;

    @Test
    void list_shouldShowFirstPageOfAllStudentsWithGroupsForFilter_whenNoParametersAreGiven() throws Exception {

        when(studentService.findPage(StudentService.ALL_GROUPS, 0)).thenReturn(ONE_PAGE);
        when(groupService.findAllOptions()).thenReturn(List.of(FIT_107));

        mockMvc.perform(get("/students"))
                .andExpect(status().isOk())
                .andExpect(view().name(StudentController.LIST_VIEW))
                .andExpect(model().attribute(StudentController.STUDENT_PAGE_ATTRIBUTE, ONE_PAGE))
                .andExpect(model().attribute(StudentController.GROUPS_ATTRIBUTE, List.of(FIT_107)))
                .andExpect(model().attribute(StudentController.GROUP_FILTER_ATTRIBUTE, StudentService.ALL_GROUPS))
                .andExpect(content().string(containsString(SHEVCHENKO.email())))
                .andExpect(content().string(containsString(FIT_107.displayName())));

    }

    @Test
    void list_shouldPassFilterAndPageToService_whenParametersAreGiven() throws Exception {

        String groupFilter = FIT_107.id().toString();

        when(studentService.findPage(groupFilter, SECOND_PAGE.getPageNumber())).thenReturn(MIDDLE_PAGE);

        mockMvc.perform(get("/students")
                        .param("group", groupFilter)
                        .param("page", String.valueOf(SECOND_PAGE.getPageNumber())))
                .andExpect(status().isOk())
                .andExpect(model().attribute(StudentController.STUDENT_PAGE_ATTRIBUTE, MIDDLE_PAGE))
                .andExpect(model().attribute(StudentController.GROUP_FILTER_ATTRIBUTE, groupFilter));

    }

    @Test
    void list_shouldShowLinksToOtherPagesThatKeepFilter_whenThereAreSeveralPages() throws Exception {

        String groupFilter = FIT_107.id().toString();
        String pageLink    = "/students?group=" + groupFilter + "&amp;page=";

        when(studentService.findPage(groupFilter, SECOND_PAGE.getPageNumber())).thenReturn(MIDDLE_PAGE);

        mockMvc.perform(get("/students")
                        .param("group", groupFilter)
                        .param("page", String.valueOf(SECOND_PAGE.getPageNumber())))
                .andExpect(content().string(containsString(pageLink + FIRST_PAGE.getPageNumber())))
                .andExpect(content().string(containsString(pageLink + SECOND_PAGE.next().getPageNumber())))
                .andExpect(content().string(containsString("Next")));

    }

    @Test
    void list_shouldContinueRowNumbersFromPreviousPages_whenLaterPageIsShown() throws Exception {

        int firstRowNumber = SECOND_PAGE.getPageSize() + 1;

        when(studentService.findPage(StudentService.ALL_GROUPS, SECOND_PAGE.getPageNumber())).thenReturn(MIDDLE_PAGE);

        mockMvc.perform(get("/students").param("page", String.valueOf(SECOND_PAGE.getPageNumber())))
                .andExpect(content().string(containsString("<td>" + firstRowNumber + "</td>")));

    }

    @Test
    void list_shouldNotShowLinksToPages_whenAllStudentsFitOnOnePage() throws Exception {

        when(studentService.findPage(StudentService.ALL_GROUPS, 0)).thenReturn(ONE_PAGE);

        mockMvc.perform(get("/students"))
                .andExpect(content().string(not(containsString("pagination"))));

    }

    @Test
    void list_shouldShowNoStudentsMessage_whenThereAreNoStudentsAtAll() throws Exception {

        when(studentService.findPage(StudentService.ALL_GROUPS, 0)).thenReturn(NO_STUDENTS);

        mockMvc.perform(get("/students"))
                .andExpect(content().string(containsString("There are no students yet.")));

    }

    @Test
    void list_shouldShowFilterMessage_whenFilterFindsNoStudents() throws Exception {

        when(studentService.findPage(StudentService.WITHOUT_GROUP, 0)).thenReturn(NO_STUDENTS);

        mockMvc.perform(get("/students").param("group", StudentService.WITHOUT_GROUP))
                .andExpect(content().string(containsString("No students found for this filter.")))
                .andExpect(content().string(not(containsString("There are no students yet."))));

    }

    @Test
    void list_shouldReturnNotFound_whenFilterIsNotKnown() throws Exception {

        String unknownFilter = "abc";

        when(studentService.findPage(unknownFilter, 0)).thenThrow(new EntityNotFoundException(unknownFilter));

        mockMvc.perform(get("/students").param("group", unknownFilter))
                .andExpect(status().isNotFound());

    }

    @Test
    void list_shouldReturnBadRequest_whenPageIsNotNumber() throws Exception {

        mockMvc.perform(get("/students").param("page", "abc"))
                .andExpect(status().isBadRequest());

    }

}
