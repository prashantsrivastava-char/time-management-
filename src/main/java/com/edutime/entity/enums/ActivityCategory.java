package com.edutime.entity.enums;

public enum ActivityCategory {
    ACADEMIC("Academic"),
    EXAM("Examination"),
    WORKSHOP("Workshop"),
    SEMINAR("Seminar"),
    DEADLINE("Deadline"),
    EVENT("Institutional Event"),
    HOLIDAY("Holiday");

    private final String displayName;

    ActivityCategory(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
