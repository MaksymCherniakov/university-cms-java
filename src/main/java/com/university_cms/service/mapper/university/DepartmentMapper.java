package com.university_cms.service.mapper.university;

import com.university_cms.dto.form.university.DepartmentForm;
import com.university_cms.model.university.Department;
import com.university_cms.model.university.Faculty;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;
import org.mapstruct.ReportingPolicy;

/**
 * Copies the fields of a department form into an existing department. MapStruct generates the implementation
 * (DepartmentMapperImpl) at build time; it calls the setters of Department.
 * <p>
 * unmappedTargetPolicy = ERROR: if Department gets a new field with a setter that is not filled here, the build fails,
 * so the field cannot be forgotten.
 * <p>
 * nullValuePropertyMappingStrategy = IGNORE: a field that is null in the form keeps its current value, so the same
 * method also works for a partial update.
 */
@Mapper(componentModel = MappingConstants.ComponentModel.SPRING, unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface DepartmentMapper {

    /** The form has only the faculty id, so the service finds the faculty and passes it in. */
    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "name", source = "form.name")
    @Mapping(target = "faculty", source = "faculty")
    void update(DepartmentForm form, Faculty faculty, @MappingTarget Department department);

}
