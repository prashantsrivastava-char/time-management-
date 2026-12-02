package com.edutime.core.export;

import com.edutime.entity.AttendanceRecord;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class JsonAttendanceExporter implements ReportExporter<AttendanceRecord> {

    @Override
    public String getFormatKey() {
        return "json";
    }

    @Override
    public String getContentType() {
        return "application/json; charset=UTF-8";
    }

    @Override
    public String getFileExtension() {
        return "json";
    }

    @Override
    public String export(List<? extends AttendanceRecord> rows) {
        StringBuilder sb = new StringBuilder("[\n");
        for (int i = 0; i < rows.size(); i++) {
            AttendanceRecord r = rows.get(i);
            sb.append("  {")
              .append("\"sessionDate\":\"").append(escapeJson(r.getClassSession().getSessionDate().toString())).append("\",")
              .append("\"courseCode\":\"").append(escapeJson(r.getClassSession().getTimetableEntry().getCourse().getCode())).append("\",")
              .append("\"courseName\":\"").append(escapeJson(r.getClassSession().getTimetableEntry().getCourse().getName())).append("\",")
              .append("\"faculty\":\"").append(escapeJson(r.getClassSession().getTimetableEntry().getFaculty().getFullName())).append("\",")
              .append("\"studentId\":\"").append(escapeJson(r.getStudent().getInstitutionalId())).append("\",")
              .append("\"studentName\":\"").append(escapeJson(r.getStudent().getFullName())).append("\",")
              .append("\"status\":\"").append(escapeJson(r.getStatus().name())).append("\",")
              .append("\"remarks\":\"").append(escapeJson(r.getRemarks() != null ? r.getRemarks() : "")).append("\"")
              .append("}");
            if (i < rows.size() - 1) {
                sb.append(',');
            }
            sb.append('\n');
        }
        sb.append(']');
        return sb.toString();
    }

    private String escapeJson(String val) {
        if (val == null) {
            return "";
        }
        return val.replace("\\", "\\\\")
                  .replace("\"", "\\\"")
                  .replace("\n", "\\n")
                  .replace("\r", "\\r");
    }
}
