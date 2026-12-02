package com.university_cms.dto.form.user;

public final class PasswordRules {

    public static final int MIN_LENGTH = 8;
    public static final int MAX_LENGTH = 72;

    public static final String LETTER_AND_DIGIT = "(?=.*\\p{L})(?=.*\\d).*";

    private PasswordRules() {
    }

}
