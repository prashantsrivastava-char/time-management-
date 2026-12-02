package com.edutime.dto;

import com.edutime.entity.enums.AttendanceStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class AttendanceSubmissionDto {

    @NotNull(message = "Timetable entry is required")
    private Long timetableEntryId;

    @NotNull(message = "Session date is required")
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private LocalDate sessionDate;

    @Size(max = 250, message = "Topic must be at most 250 characters")
    private String topic;

    @Valid
    private List<StudentAttendanceEntry> entries = new ArrayList<>();

    public Long getTimetableEntryId() { return timetableEntryId; }
    public void setTimetableEntryId(Long timetableEntryId) { this.timetableEntryId = timetableEntryId; }
    public LocalDate getSessionDate() { return sessionDate; }
    public void setSessionDate(LocalDate sessionDate) { this.sessionDate = sessionDate; }
    public String getTopic() { return topic; }
    public void setTopic(String topic) { this.topic = topic; }
    public List<StudentAttendanceEntry> getEntries() { return entries; }
    public void setEntries(List<StudentAttendanceEntry> entries) { this.entries = entries; }

    public static class StudentAttendanceEntry {
        @NotNull
        private Long studentId;
        private String institutionalId;
        private String studentName;

        @NotNull(message = "Attendance status is required")
        private AttendanceStatus status = AttendanceStatus.PRESENT;

        @Size(max = 250, message = "Remarks must be at most 250 characters")
        private String remarks;

        public Long getStudentId() { return studentId; }
        public void setStudentId(Long studentId) { this.studentId = studentId; }
        public String getInstitutionalId() { return institutionalId; }
        public void setInstitutionalId(String institutionalId) { this.institutionalId = institutionalId; }
        public String getStudentName() { return studentName; }
        public void setStudentName(String studentName) { this.studentName = studentName; }
        public AttendanceStatus getStatus() { return status; }
        public void setStatus(AttendanceStatus status) { this.status = status; }
        public String getRemarks() { return remarks; }
        public void setRemarks(String remarks) { this.remarks = remarks; }
    }
}
