package com.university_cms.service.mapper.university;

import com.university_cms.dto.form.university.SubjectForm;
import com.university_cms.model.university.Department;
import com.university_cms.model.university.Subject;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;
import org.mapstruct.ReportingPolicy;

/**
 * Copies the fields of a subject form into an existing subject; see DepartmentMapper for how the mappers work.
 */
@Mapper(componentModel = MappingConstants.ComponentModel.SPRING, unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface SubjectMapper {

    /**
     * The form has only the department id, so the service finds the department and passes it in.
     * "name" is in the form and in the department, so the rule says which one to take.
     */
    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "name", source = "form.name")
    @Mapping(target = "code", source = "form.code")
    @Mapping(target = "department", source = "department")
    void update(SubjectForm form, Department department, @MappingTarget Subject subject);

}
