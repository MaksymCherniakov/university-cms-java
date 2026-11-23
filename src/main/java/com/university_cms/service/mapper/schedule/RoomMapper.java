package com.university_cms.service.mapper.schedule;

import com.university_cms.dto.form.schedule.RoomForm;
import com.university_cms.model.schedule.Room;
import com.university_cms.service.mapper.university.DepartmentMapper;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.MappingConstants;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;
import org.mapstruct.ReportingPolicy;

/**
 * Copies the fields of a room form into an existing room; see DepartmentMapper for how the mappers work.
 * The form and the room have the same field names, so no @Mapping rules are needed.
 */
@Mapper(componentModel = MappingConstants.ComponentModel.SPRING, unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface RoomMapper {

    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    void update(RoomForm form, @MappingTarget Room room);

}
