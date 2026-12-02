package com.edutime.jdbc;

public class ClassroomUtilizationRow {
    private final String roomCode;
    private final String building;
    private final int capacity;
    private final long scheduledClasses;

    public ClassroomUtilizationRow(String roomCode, String building, int capacity, long scheduledClasses) {
        this.roomCode = roomCode;
        this.building = building;
        this.capacity = capacity;
        this.scheduledClasses = scheduledClasses;
    }

    public String getRoomCode() { return roomCode; }
    public String getBuilding() { return building; }
    public int getCapacity() { return capacity; }
    public long getScheduledClasses() { return scheduledClasses; }
}
