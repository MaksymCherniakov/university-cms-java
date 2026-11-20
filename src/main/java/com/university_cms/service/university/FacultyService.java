package com.university_cms.service.university;

import com.university_cms.dto.form.university.FacultyForm;
import com.university_cms.dto.row.university.FacultyRow;
import com.university_cms.model.university.Faculty;
import com.university_cms.repository.university.FacultyRepository;
import com.university_cms.service.mapper.university.FacultyMapper;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class FacultyService {

    private final FacultyRepository facultyRepository;
    private final FacultyMapper     facultyMapper;

    public FacultyService(FacultyRepository facultyRepository, FacultyMapper facultyMapper) {
        this.facultyRepository = facultyRepository;
        this.facultyMapper     = facultyMapper;
    }

    public List<Faculty> findAll() {
        return facultyRepository.findAll();
    }

    public List<FacultyRow> findAllRows() {
        return facultyRepository.findAll(Sort.by("name")).stream()
                .map(FacultyService::toRow)
                .toList();
    }

    private static FacultyRow toRow(Faculty faculty) {
        return new FacultyRow(faculty.getId(), faculty.getName(), faculty.getShortName());
    }

    public Faculty findById(Long id) {
        return facultyRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Faculty %d not found".formatted(id)));
    }

    @Transactional
    public Faculty create(FacultyForm form) {

        Faculty faculty = new Faculty(form.getName(), form.getShortName());

        return facultyRepository.save(faculty);

    }

    /** The changes are saved at commit by Hibernate dirty checking, so no explicit save() is needed. */
    @Transactional
    public Faculty update(Long id, FacultyForm form) {

        Faculty faculty = findById(id);

        facultyMapper.update(form, faculty);

        return faculty;

    }

    /** Fails with DataIntegrityViolationException if departments or groups still refer to the faculty. */
    @Transactional
    public void deleteById(Long id) {
        facultyRepository.deleteById(id);
    }

}
