package com.edutime.entity.enums;

public enum TimetableStatus {
    ACTIVE("Active"),
    CANCELLED("Cancelled");

    private final String displayName;

    TimetableStatus(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
