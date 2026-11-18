package com.university_cms.service.sampledata;

import com.university_cms.dto.sampledata.SampleData.FacultyData;
import com.university_cms.model.Faculty;
import com.university_cms.repository.FacultyRepository;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Creates the faculties of sample-data.json.
 */
@Component
@Profile("create-sample-data")
public class FacultySampleData {

    private final FacultyRepository facultyRepository;

    public FacultySampleData(FacultyRepository facultyRepository) {
        this.facultyRepository = facultyRepository;
    }

    public List<Faculty> create(List<FacultyData> facultyDataList) {

        List<Faculty> faculties = facultyDataList.stream()
                .map(FacultySampleData::faculty)
                .toList();

        facultyRepository.saveAll(faculties);

        return faculties;

    }

    private static Faculty faculty(FacultyData facultyData) {

        Faculty faculty = new Faculty();
        faculty.setName(facultyData.name());
        faculty.setShortName(facultyData.shortName());

        return faculty;

    }

}
