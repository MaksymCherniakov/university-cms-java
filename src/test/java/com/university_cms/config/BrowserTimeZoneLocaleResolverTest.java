package com.university_cms.config;

import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.context.i18n.TimeZoneAwareLocaleContext;
import org.springframework.mock.web.MockHttpServletRequest;

import java.time.ZoneId;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class BrowserTimeZoneLocaleResolverTest {

    private static final ZoneId BROWSER_ZONE = ZoneId.of("Europe/Kyiv");

    private final BrowserTimeZoneLocaleResolver resolver = new BrowserTimeZoneLocaleResolver();
    private final MockHttpServletRequest        request  = new MockHttpServletRequest();

    @Test
    void resolveLocaleContext_shouldTakeZoneFromCookie_whenCookieHasValidZone() {

        request.setCookies(new Cookie(BrowserTimeZoneLocaleResolver.TIME_ZONE_COOKIE, BROWSER_ZONE.getId()));

        TimeZoneAwareLocaleContext context = (TimeZoneAwareLocaleContext) resolver.resolveLocaleContext(request);

        assertThat(context.getTimeZone()).isEqualTo(TimeZone.getTimeZone(BROWSER_ZONE));

    }

    @Test
    void resolveLocaleContext_shouldHaveNoZone_whenCookieIsMissing() {

        TimeZoneAwareLocaleContext context = (TimeZoneAwareLocaleContext) resolver.resolveLocaleContext(request);

        assertThat(context.getTimeZone()).isNull();

    }

    @Test
    void resolveLocaleContext_shouldHaveNoZone_whenCookieHasUnknownZone() {

        request.setCookies(new Cookie(BrowserTimeZoneLocaleResolver.TIME_ZONE_COOKIE, "Nowhere/Nothing"));

        TimeZoneAwareLocaleContext context = (TimeZoneAwareLocaleContext) resolver.resolveLocaleContext(request);

        assertThat(context.getTimeZone()).isNull();

    }

    @Test
    void resolveLocaleContext_shouldIgnoreOtherCookies_whenTimeZoneCookieIsMissing() {

        request.setCookies(new Cookie("other", BROWSER_ZONE.getId()));

        TimeZoneAwareLocaleContext context = (TimeZoneAwareLocaleContext) resolver.resolveLocaleContext(request);

        assertThat(context.getTimeZone()).isNull();

    }

    @Test
    void resolveLocaleContext_shouldTakeLanguageFromHeader_whenHeaderIsSent() {

        request.addHeader("Accept-Language", "de");
        resolver.setSupportedLocales(List.of(Locale.GERMAN));

        assertThat(resolver.resolveLocaleContext(request).getLocale()).isEqualTo(Locale.GERMAN);

    }

    @Test
    void setLocaleContext_shouldThrowUnsupportedOperationException_whenCalled() {

        assertThatThrownBy(() -> resolver.setLocaleContext(request, null, null))
                .isInstanceOf(UnsupportedOperationException.class);

    }

}
