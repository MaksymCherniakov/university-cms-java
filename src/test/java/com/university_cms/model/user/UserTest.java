package com.university_cms.model.user;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class UserTest {

    private static final String EMAIL_AS_TYPED   = "  Ivan.Petrenko@Example.COM ";
    private static final String NORMALIZED_EMAIL = "ivan.petrenko@example.com";

    @Test
    void setEmail_shouldStoreEmailTrimmedAndInLowerCase_whenEmailHasSpacesAndUpperCase() {

        User user = new User();

        user.setEmail(EMAIL_AS_TYPED);

        assertThat(user.getEmail()).isEqualTo(NORMALIZED_EMAIL);

    }

    @Test
    void setEmail_shouldKeepNull_whenEmailIsNull() {

        User user = new User();

        user.setEmail(null);

        assertThat(user.getEmail()).isNull();

    }

}
