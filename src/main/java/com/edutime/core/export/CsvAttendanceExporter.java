package com.edutime.core.export;

import com.edutime.entity.AttendanceRecord;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class CsvAttendanceExporter implements ReportExporter<AttendanceRecord> {

    @Override
    public String getFormatKey() {
        return "csv";
    }

    @Override
    public String getContentType() {
        return "text/csv; charset=UTF-8";
    }

    @Override
    public String getFileExtension() {
        return "csv";
    }

    @Override
    public String export(List<? extends AttendanceRecord> rows) {
        StringBuilder csv = new StringBuilder();
        csv.append("Session Date,Course Code,Course Name,Faculty,Student ID,Student Name,Status,Remarks,Updated At\n");
        for (AttendanceRecord r : rows) {
            csv.append(escapeCsv(r.getClassSession().getSessionDate().toString())).append(',')
               .append(escapeCsv(r.getClassSession().getTimetableEntry().getCourse().getCode())).append(',')
               .append(escapeCsv(r.getClassSession().getTimetableEntry().getCourse().getName())).append(',')
               .append(escapeCsv(r.getClassSession().getTimetableEntry().getFaculty().getFullName())).append(',')
               .append(escapeCsv(r.getStudent().getInstitutionalId())).append(',')
               .append(escapeCsv(r.getStudent().getFullName())).append(',')
               .append(escapeCsv(r.getStatus().name())).append(',')
               .append(escapeCsv(r.getRemarks())).append(',')
               .append(escapeCsv(r.getUpdatedAt().toString())).append('\n');
        }
        return csv.toString();
    }

    public String escapeCsv(String raw) {
        if (raw == null) {
            return "";
        }
        String value = raw;
        if (!value.isEmpty()) {
            char first = value.charAt(0);
            if (first == '=' || first == '+' || first == '-' || first == '@') {
                value = "'" + value;
            }
        }
        boolean needsQuotes = value.contains(",") || value.contains("\"") || value.contains("\n") || value.contains("\r");
        return needsQuotes ? "\"" + value.replace("\"", "\"\"") + "\"" : value;
    }
}
