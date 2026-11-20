package com.university_cms.service.mapper.schedule;

import com.university_cms.dto.form.schedule.LessonForm;
import com.university_cms.model.schedule.Lesson;
import com.university_cms.model.schedule.Room;
import com.university_cms.model.schedule.TimeSlot;
import com.university_cms.model.university.Group;
import com.university_cms.model.university.Subject;
import com.university_cms.model.university.Teacher;
import com.university_cms.service.mapper.university.DepartmentMapper;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;
import org.mapstruct.ReportingPolicy;

import java.util.Set;

/**
 * Copies the fields of a lesson form into an existing lesson; see DepartmentMapper for how the mappers work.
 */
@Mapper(componentModel = MappingConstants.ComponentModel.SPRING, unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface LessonMapper {

    /**
     * The form has only ids, so the service finds the linked records and passes them in.
     * "cancelled" and "series" are not in the form: a lesson is cancelled by LessonService.cancel.
     */
    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "subject", source = "subject")
    @Mapping(target = "teacher", source = "teacher")
    @Mapping(target = "room", source = "room")
    @Mapping(target = "timeSlot", source = "timeSlot")
    @Mapping(target = "date", source = "form.date")
    @Mapping(target = "type", source = "form.type")
    @Mapping(target = "groups", source = "groups")
    @Mapping(target = "cancelled", ignore = true)
    @Mapping(target = "series", ignore = true)
    void update(LessonForm form, Subject subject, Teacher teacher, Room room, TimeSlot timeSlot, Set<Group> groups,
                @MappingTarget Lesson lesson);

}
