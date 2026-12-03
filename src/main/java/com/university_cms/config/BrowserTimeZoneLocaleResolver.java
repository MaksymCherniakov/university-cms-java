package com.university_cms.config;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.i18n.LocaleContext;
import org.springframework.context.i18n.SimpleTimeZoneAwareLocaleContext;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.DispatcherServlet;
import org.springframework.web.servlet.LocaleContextResolver;
import org.springframework.web.servlet.i18n.AcceptHeaderLocaleResolver;

import java.time.DateTimeException;
import java.time.ZoneId;
import java.util.Locale;
import java.util.TimeZone;

/**
 * Takes the language from the header Accept-Language, as before, and the time zone from the cookie
 * {@value #TIME_ZONE_COOKIE}, which {@code timezone.js} sets from the browser of the user. Spring keeps the zone in
 * {@code LocaleContextHolder} for the request, so "today" is the day of the user. Without a valid cookie (the first
 * request, JavaScript is off) the zone of the server is used.
 */
@Component(DispatcherServlet.LOCALE_RESOLVER_BEAN_NAME)
public class BrowserTimeZoneLocaleResolver extends AcceptHeaderLocaleResolver implements LocaleContextResolver {

    public static final String TIME_ZONE_COOKIE = "timezone";

    @Override
    public LocaleContext resolveLocaleContext(HttpServletRequest request) {

        Locale locale = resolveLocale(request);

        return new SimpleTimeZoneAwareLocaleContext(locale, timeZoneOf(request));

    }

    @Override
    public void setLocaleContext(HttpServletRequest request, HttpServletResponse response,
                                 LocaleContext localeContext) {
        throw new UnsupportedOperationException("The language and the time zone come from the request");
    }

    private static TimeZone timeZoneOf(HttpServletRequest request) {

        Cookie[] cookies = request.getCookies();

        if (cookies == null) {
            return null;
        }

        for (Cookie cookie : cookies) {

            if (TIME_ZONE_COOKIE.equals(cookie.getName())) {

                try {
                    return TimeZone.getTimeZone(ZoneId.of(cookie.getValue()));
                } catch (DateTimeException _) {
                    return null;
                }

            }

        }

        return null;

    }

}
