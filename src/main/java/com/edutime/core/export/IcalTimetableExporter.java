package com.edutime.core.export;

import com.edutime.entity.TimetableEntry;
import org.springframework.stereotype.Component;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;
import java.util.List;

/**
 * RFC 5545 iCalendar (.ics) exporter enabling Faculty and Students to import
 * their weekly academic schedule into Google Calendar, Outlook, or Apple Calendar.
 */
@Component
public class IcalTimetableExporter implements ReportExporter<TimetableEntry> {

    private static final DateTimeFormatter ICS_DT = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss");

    @Override
    public String getFormatKey() {
        return "ics";
    }

    @Override
    public String getContentType() {
        return "text/calendar; charset=UTF-8";
    }

    @Override
    public String getFileExtension() {
        return "ics";
    }

    @Override
    public String export(List<? extends TimetableEntry> rows) {
        StringBuilder ics = new StringBuilder();
        ics.append("BEGIN:VCALENDAR\r\n");
        ics.append("VERSION:2.0\r\n");
        ics.append("PRODID:-//EduTime//Time Management for Educational Institutions//EN\r\n");
        ics.append("CALSCALE:GREGORIAN\r\n");

        LocalDate anchor = LocalDate.now();
        for (TimetableEntry entry : rows) {
            LocalDate nextDate = anchor.with(TemporalAdjusters.nextOrSame(entry.getDayOfWeek()));
            LocalDateTime start = LocalDateTime.of(nextDate, entry.getStartTime());
            LocalDateTime end = LocalDateTime.of(nextDate, entry.getEndTime());
            String rruleDay = toIcalDay(entry.getDayOfWeek());

            ics.append("BEGIN:VEVENT\r\n");
            ics.append("UID:edutime-tt-").append(entry.getId()).append("@edutime.local\r\n");
            ics.append("DTSTAMP:").append(LocalDateTime.now().format(ICS_DT)).append("\r\n");
            ics.append("DTSTART:").append(start.format(ICS_DT)).append("\r\n");
            ics.append("DTEND:").append(end.format(ICS_DT)).append("\r\n");
            ics.append("RRULE:FREQ=WEEKLY;BYDAY=").append(rruleDay).append(";COUNT=16\r\n");
            ics.append("SUMMARY:").append(sanitize(entry.getCourse().getCode() + " - " + entry.getCourse().getName())).append("\r\n");
            ics.append("LOCATION:").append(sanitize(entry.getClassroom().getRoomCode() + " (" + entry.getClassroom().getBuilding() + ")")).append("\r\n");
            ics.append("DESCRIPTION:").append(sanitize("Instructor: " + entry.getFaculty().getFullName()
                    + " | Cohort: " + entry.getCohort().getCode())).append("\r\n");
            ics.append("END:VEVENT\r\n");
        }

        ics.append("END:VCALENDAR\r\n");
        return ics.toString();
    }

    private String toIcalDay(DayOfWeek day) {
        return switch (day) {
            case MONDAY -> "MO";
            case TUESDAY -> "TU";
            case WEDNESDAY -> "WE";
            case THURSDAY -> "TH";
            case FRIDAY -> "FR";
            case SATURDAY -> "SA";
            case SUNDAY -> "SU";
        };
    }

    private String sanitize(String text) {
        return text == null ? "" : text.replace("\r", "").replace("\n", " ").replace(",", "\\,").replace(";", "\\;");
    }
}
