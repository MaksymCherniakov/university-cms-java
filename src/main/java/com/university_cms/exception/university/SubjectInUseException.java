package com.university_cms.exception.university;

/**
 * A subject cannot be deleted because lessons still use it (US-52). The controller shows a message on the list page.
 */
public class SubjectInUseException extends RuntimeException {

    public SubjectInUseException(Long subjectId) {
        super("Subject %d is used by lessons".formatted(subjectId));
    }

}
