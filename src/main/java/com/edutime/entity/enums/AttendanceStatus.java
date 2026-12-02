package com.edutime.entity.enums;

public enum AttendanceStatus {
    PRESENT("Present", "success"),
    LATE("Late", "warning"),
    ABSENT("Absent", "danger");

    private final String displayName;
    private final String badgeClass;

    AttendanceStatus(String displayName, String badgeClass) {
        this.displayName = displayName;
        this.badgeClass = badgeClass;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getBadgeClass() {
        return badgeClass;
    }
}
