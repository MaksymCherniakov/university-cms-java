package com.university_cms.service.mapper;

import com.university_cms.dto.form.TimeSlotForm;
import com.university_cms.model.TimeSlot;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.MappingConstants;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;
import org.mapstruct.ReportingPolicy;

/**
 * Copies the fields of a pair form into an existing pair; see DepartmentMapper for how the mappers work.
 * The form and the pair have the same field names, so no @Mapping rules are needed.
 */
@Mapper(componentModel = MappingConstants.ComponentModel.SPRING, unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface TimeSlotMapper {

    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    void update(TimeSlotForm form, @MappingTarget TimeSlot timeSlot);

}
