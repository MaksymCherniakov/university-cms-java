package com.university_cms.controller.enums;

/**
 * Groups of the main menu. In the navbar every group is a drop-down list,
 * on the welcome page every group is a block of cards. The order here is the order on the page.
 */
public enum MenuGroup {

    REFERENCE_DATA("menu.group.referenceData"),
    PEOPLE("menu.group.people"),
    SCHEDULE("menu.group.schedule"),
    ADMINISTRATION("menu.group.administration");

    private final String messageKey;

    MenuGroup(String messageKey) {
        this.messageKey = messageKey;
    }

    public String getMessageKey() {
        return messageKey;
    }

}
