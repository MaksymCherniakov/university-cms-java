package com.university_cms.service.time;

import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

@Component
public class CurrentDate {

    public LocalDate today() {
        return LocalDate.now(LocaleContextHolder.getTimeZone().toZoneId());
    }

}
