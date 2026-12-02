package com.edutime.dto;

import java.time.DayOfWeek;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class FacultyWorkloadDto {
    private Long facultyId;
    private String institutionalId;
    private String facultyName;
    private String email;
    private String departmentName;
    private Map<DayOfWeek, Long> dailyMinutes = new LinkedHashMap<>();
    private long weeklyTotalMinutes;
    private int activeClassCount;
    private List<String> assignedCourseCodes;

    public String getWeeklyHoursFormatted() {
        long hours = weeklyTotalMinutes / 60;
        long mins = weeklyTotalMinutes % 60;
        return String.format("%dh %02dm", hours, mins);
    }

    public double getWeeklyHoursDecimal() {
        return Math.round((weeklyTotalMinutes / 60.0) * 100.0) / 100.0;
    }

    public String formatDayHours(DayOfWeek day) {
        long mins = dailyMinutes.getOrDefault(day, 0L);
        if (mins == 0) {
            return "—";
        }
        return String.format("%dh %02dm", mins / 60, mins % 60);
    }

    public Long getFacultyId() { return facultyId; }
    public void setFacultyId(Long facultyId) { this.facultyId = facultyId; }
    public String getInstitutionalId() { return institutionalId; }
    public void setInstitutionalId(String institutionalId) { this.institutionalId = institutionalId; }
    public String getFacultyName() { return facultyName; }
    public void setFacultyName(String facultyName) { this.facultyName = facultyName; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getDepartmentName() { return departmentName; }
    public void setDepartmentName(String departmentName) { this.departmentName = departmentName; }
    public Map<DayOfWeek, Long> getDailyMinutes() { return dailyMinutes; }
    public void setDailyMinutes(Map<DayOfWeek, Long> dailyMinutes) { this.dailyMinutes = dailyMinutes; }
    public long getWeeklyTotalMinutes() { return weeklyTotalMinutes; }
    public void setWeeklyTotalMinutes(long weeklyTotalMinutes) { this.weeklyTotalMinutes = weeklyTotalMinutes; }
    public int getActiveClassCount() { return activeClassCount; }
    public void setActiveClassCount(int activeClassCount) { this.activeClassCount = activeClassCount; }
    public List<String> getAssignedCourseCodes() { return assignedCourseCodes; }
    public void setAssignedCourseCodes(List<String> assignedCourseCodes) { this.assignedCourseCodes = assignedCourseCodes; }
}
