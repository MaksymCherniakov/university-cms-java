package com.university_cms.model.user;

import com.university_cms.util.EmailUtils;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

/**
 * Puts the email in the form in which it is stored (trimmed, lower case). Hibernate applies it when the email is
 * written and also to a query parameter that is compared with the attribute, so a query is simply
 * {@code WHERE user.email = :email} and finds the user whatever the case of the given email is.
 */
@Converter
public class LowerCaseEmailConverter implements AttributeConverter<String, String> {

    @Override
    public String convertToDatabaseColumn(String email) {
        return EmailUtils.normalize(email);
    }

    @Override
    public String convertToEntityAttribute(String email) {
        return email;
    }

}
