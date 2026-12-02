package com.edutime.entity.enums;

public enum TargetAudience {
    ALL("All Users"),
    FACULTY("Faculty Only"),
    STUDENTS("Students Only");

    private final String displayName;

    TargetAudience(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
