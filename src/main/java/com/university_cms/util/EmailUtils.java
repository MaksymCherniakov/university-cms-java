package com.university_cms.util;

import java.util.Locale;

/**
 * Rules for an email that are the same in every module: an email is stored and searched trimmed and in lower case.
 */
public final class EmailUtils {

    private EmailUtils() {
    }

    public static String normalize(String email) {
        return email == null ? null : email.trim().toLowerCase(Locale.ROOT);
    }

}
