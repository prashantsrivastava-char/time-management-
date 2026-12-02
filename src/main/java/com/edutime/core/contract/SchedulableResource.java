package com.edutime.core.contract;

/**
 * Common contract for academic resources that can be allocated to timetable slots
 * (Faculty, Classroom, Student Cohort), enabling polymorphic conflict diagnostics.
 */
public interface SchedulableResource {
    Long getId();
    String getResourceType();
    String getResourceCode();
    String getDisplayLabel();
}
