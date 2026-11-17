package com.university_cms.service.sampledata;

import com.university_cms.model.Faculty;
import com.university_cms.model.Group;
import com.university_cms.repository.GroupRepository;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Sample groups. A group name has three digits: the first one is the year of study (1-6), the other two are the
 * group number in that year (SPEC rule 13), so the groups are shown as FIT-107, FIT-108, FIT-207, ECO-101, ECO-201.
 */
@Component
@Profile("create-sample-data")
public class GroupSampleData {

    private final GroupRepository groupRepository;

    public GroupSampleData(GroupRepository groupRepository) {
        this.groupRepository = groupRepository;
    }

    public List<Group> create(List<Faculty> faculties) {

        Map<String, Faculty> facultiesByShortName = faculties.stream()
                .collect(Collectors.toMap(Faculty::getShortName, Function.identity()));

        Faculty fit = facultiesByShortName.get(FacultySampleData.FIT);
        Faculty eco = facultiesByShortName.get(FacultySampleData.ECO);

        List<Group> groups = List.of(
                group("107", fit),
                group("108", fit),
                group("207", fit),
                group("101", eco),
                group("201", eco));

        groupRepository.saveAll(groups);

        return groups;

    }

    private static Group group(String name, Faculty faculty) {

        Group group = new Group();
        group.setName(name);
        group.setFaculty(faculty);

        return group;

    }

}
