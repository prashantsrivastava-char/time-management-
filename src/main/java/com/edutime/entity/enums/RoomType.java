package com.edutime.entity.enums;

public enum RoomType {
    LECTURE_HALL("Lecture Hall"),
    LAB("Laboratory"),
    SEMINAR_ROOM("Seminar Room"),
    AUDITORIUM("Auditorium");

    private final String displayName;

    RoomType(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
