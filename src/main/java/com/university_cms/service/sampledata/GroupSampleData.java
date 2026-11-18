package com.university_cms.service.sampledata;

import com.university_cms.dto.sampledata.SampleData.GroupData;
import com.university_cms.model.Faculty;
import com.university_cms.model.Group;
import com.university_cms.repository.GroupRepository;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Creates the groups of sample-data.json. A group refers to its faculty by the faculty short name.
 */
@Component
@Profile("create-sample-data")
public class GroupSampleData {

    private final GroupRepository groupRepository;

    public GroupSampleData(GroupRepository groupRepository) {
        this.groupRepository = groupRepository;
    }

    public List<Group> create(List<GroupData> groupDataList, List<Faculty> faculties) {

        Map<String, Faculty> facultiesByShortName = faculties.stream()
                .collect(Collectors.toMap(Faculty::getShortName, faculty -> faculty));

        List<Group> groups = groupDataList.stream()
                .map(groupData -> {
                    Group group = new Group();
                    group.setName(groupData.name());
                    group.setFaculty(Objects.requireNonNull(facultiesByShortName.get(groupData.faculty()),
                            "sample-data.json: no faculty " + groupData.faculty()));
                    return group;
                })
                .toList();

        groupRepository.saveAll(groups);

        return groups;

    }

}
