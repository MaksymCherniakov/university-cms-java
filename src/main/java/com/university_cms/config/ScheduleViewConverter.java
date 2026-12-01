package com.university_cms.config;

import com.university_cms.service.schedule.ScheduleView;
import org.springframework.core.convert.converter.Converter;
import org.springframework.stereotype.Component;

import java.util.Locale;

@Component
public class ScheduleViewConverter implements Converter<String, ScheduleView> {

    @Override
    public ScheduleView convert(String source) {
        return ScheduleView.valueOf(source.toUpperCase(Locale.ROOT));
    }

}
