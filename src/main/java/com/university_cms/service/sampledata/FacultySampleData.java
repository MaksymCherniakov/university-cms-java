package com.university_cms.service.sampledata;

import com.university_cms.model.Faculty;
import com.university_cms.repository.FacultyRepository;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Sample faculties: FIT and ECO.
 */
@Component
@Profile("create-sample-data")
public class FacultySampleData {

    static final String FIT = "FIT";
    static final String ECO = "ECO";

    private final FacultyRepository facultyRepository;

    public FacultySampleData(FacultyRepository facultyRepository) {
        this.facultyRepository = facultyRepository;
    }

    public List<Faculty> create() {

        List<Faculty> faculties = List.of(
                faculty("Faculty of Information Technology", FIT),
                faculty("Faculty of Economics", ECO));

        facultyRepository.saveAll(faculties);

        return faculties;

    }

    private static Faculty faculty(String name, String shortName) {

        Faculty faculty = new Faculty();
        faculty.setName(name);
        faculty.setShortName(shortName);

        return faculty;

    }

}
