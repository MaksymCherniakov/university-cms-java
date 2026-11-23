package com.university_cms.model.user;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class LowerCaseEmailConverterTest {

    private final LowerCaseEmailConverter converter = new LowerCaseEmailConverter();

    @Test
    void convertToDatabaseColumn_shouldTrimAndPutInLowerCase_whenEmailIsTypedInMixedCase() {

        assertThat(converter.convertToDatabaseColumn("  Ivan.Petrenko@Example.COM "))
                .isEqualTo("ivan.petrenko@example.com");

    }

    @Test
    void convertToDatabaseColumn_shouldReturnNull_whenEmailIsNull() {

        assertThat(converter.convertToDatabaseColumn(null)).isNull();

    }

    @Test
    void convertToEntityAttribute_shouldReturnEmailAsIs_whenEmailIsRead() {

        assertThat(converter.convertToEntityAttribute("ivan.petrenko@example.com"))
                .isEqualTo("ivan.petrenko@example.com");

    }

}
