package com.university_cms.util;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class EmailUtilsTest {

    @Test
    void normalize_shouldTrimAndPutInLowerCase_whenEmailIsTypedInMixedCase() {

        assertThat(EmailUtils.normalize("  Ivan.Petrenko@Example.COM ")).isEqualTo("ivan.petrenko@example.com");

    }

    @Test
    void normalize_shouldReturnNull_whenEmailIsNull() {

        assertThat(EmailUtils.normalize(null)).isNull();

    }

}
