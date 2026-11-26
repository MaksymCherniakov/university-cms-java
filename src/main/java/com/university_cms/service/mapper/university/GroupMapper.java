package com.university_cms.service.mapper.university;

import com.university_cms.dto.form.university.GroupForm;
import com.university_cms.model.university.Faculty;
import com.university_cms.model.university.Group;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING, unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface GroupMapper {

    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "name", source = "form.name")
    @Mapping(target = "faculty", source = "faculty")
    @Mapping(target = "students", ignore = true)
    void update(GroupForm form, Faculty faculty, @MappingTarget Group group);

}
