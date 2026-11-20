package com.university_cms.service.mapper.university;

import com.university_cms.dto.form.university.FacultyForm;
import com.university_cms.model.university.Faculty;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.MappingConstants;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;
import org.mapstruct.ReportingPolicy;

/**
 * Copies the fields of a faculty form into an existing faculty; see DepartmentMapper for how the mappers work.
 * The form and the faculty have the same field names, so no @Mapping rules are needed.
 */
@Mapper(componentModel = MappingConstants.ComponentModel.SPRING, unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface FacultyMapper {

    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    void update(FacultyForm form, @MappingTarget Faculty faculty);

}
