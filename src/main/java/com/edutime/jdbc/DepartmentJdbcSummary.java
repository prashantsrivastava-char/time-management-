package com.edutime.jdbc;

public class DepartmentJdbcSummary {
    private final String departmentCode;
    private final String departmentName;
    private final long activeCourseCount;
    private final long activeTimetableCount;
    private final long attendanceMarksCount;

    public DepartmentJdbcSummary(String departmentCode,
                                 String departmentName,
                                 long activeCourseCount,
                                 long activeTimetableCount,
                                 long attendanceMarksCount) {
        this.departmentCode = departmentCode;
        this.departmentName = departmentName;
        this.activeCourseCount = activeCourseCount;
        this.activeTimetableCount = activeTimetableCount;
        this.attendanceMarksCount = attendanceMarksCount;
    }

    public String getDepartmentCode() { return departmentCode; }
    public String getDepartmentName() { return departmentName; }
    public long getActiveCourseCount() { return activeCourseCount; }
    public long getActiveTimetableCount() { return activeTimetableCount; }
    public long getAttendanceMarksCount() { return attendanceMarksCount; }
}
