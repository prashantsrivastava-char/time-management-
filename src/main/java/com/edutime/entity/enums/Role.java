package com.edutime.entity.enums;

public enum Role {
    ADMIN("Administrator"),
    FACULTY("Faculty"),
    STUDENT("Student");

    private final String displayName;

    Role(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
