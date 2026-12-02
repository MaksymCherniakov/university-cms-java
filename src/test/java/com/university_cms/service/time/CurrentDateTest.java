package com.university_cms.service.time;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.i18n.LocaleContextHolder;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.TimeZone;

import static org.assertj.core.api.Assertions.assertThat;

class CurrentDateTest {

    private static final ZoneId EARLIEST_ZONE = ZoneId.of("Pacific/Pago_Pago");
    private static final ZoneId LATEST_ZONE   = ZoneId.of("Pacific/Kiritimati");

    private final CurrentDate currentDate = new CurrentDate();

    @AfterEach
    void resetTimeZone() {
        LocaleContextHolder.resetLocaleContext();
    }

    @Test
    void today_shouldBeDayOfZoneOfUser_whenZoneIsSetForRequest() {

        LocaleContextHolder.setTimeZone(TimeZone.getTimeZone(LATEST_ZONE));

        assertThat(currentDate.today()).isBetween(LocalDate.now(LATEST_ZONE).minusDays(1), LocalDate.now(LATEST_ZONE));

        LocaleContextHolder.setTimeZone(TimeZone.getTimeZone(EARLIEST_ZONE));

        assertThat(currentDate.today()).isBetween(LocalDate.now(EARLIEST_ZONE).minusDays(1),
                LocalDate.now(EARLIEST_ZONE));

    }

    @Test
    void today_shouldBeLaterInZoneEastOfOtherZone_whenZonesAreFarApart() {

        LocaleContextHolder.setTimeZone(TimeZone.getTimeZone(EARLIEST_ZONE));
        LocalDate earliestToday = currentDate.today();

        LocaleContextHolder.setTimeZone(TimeZone.getTimeZone(LATEST_ZONE));
        LocalDate latestToday = currentDate.today();

        assertThat(latestToday).isAfter(earliestToday);

    }

    @Test
    void today_shouldBeDayOfZoneOfServer_whenNoZoneIsSet() {

        assertThat(currentDate.today()).isBetween(LocalDate.now(ZoneId.systemDefault()).minusDays(1),
                LocalDate.now(ZoneId.systemDefault()));

    }

}
