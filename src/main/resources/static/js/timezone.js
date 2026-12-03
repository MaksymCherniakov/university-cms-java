/*
 * Saves the time zone of the browser in the cookie "timezone". The server reads it (BrowserTimeZoneLocaleResolver) to
 * know what "today" is for the user, for example to decide that a lesson is past.
 */
(function () {

    const zone = Intl.DateTimeFormat().resolvedOptions().timeZone;

    if (zone && !document.cookie.split('; ').includes('timezone=' + zone)) {
        document.cookie = 'timezone=' + zone + '; path=/; max-age=31536000; SameSite=Lax';
    }

})();
