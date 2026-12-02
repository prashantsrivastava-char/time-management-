package com.edutime.servlet;

import com.edutime.core.export.IcalTimetableExporter;
import com.edutime.entity.TimetableEntry;
import com.edutime.entity.enums.TimetableStatus;
import com.edutime.security.CustomUserDetails;
import com.edutime.service.TimetableService;
import com.edutime.service.concurrency.AsyncTelemetryAndTaskService;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.io.IOException;
import java.io.PrintWriter;
import java.util.List;

/**
 * Jakarta HttpServlet exporting role-scoped timetable feeds in iCalendar (.ics)
 * or JSON format using polymorphic ReportExporter support.
 */
public class TimetableFeedServlet extends HttpServlet {

    private final TimetableService timetableService;
    private final IcalTimetableExporter icalExporter;
    private final AsyncTelemetryAndTaskService telemetryService;

    public TimetableFeedServlet(TimetableService timetableService,
                                IcalTimetableExporter icalExporter,
                                AsyncTelemetryAndTaskService telemetryService) {
        this.timetableService = timetableService;
        this.icalExporter = icalExporter;
        this.telemetryService = telemetryService;
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof CustomUserDetails currentUser)) {
            resp.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Authentication required");
            return;
        }

        telemetryService.recordServletRequest();

        List<TimetableEntry> entries = switch (currentUser.getRole()) {
            case ADMIN -> timetableService.searchTimetable(null, null, null, null, null, null, TimetableStatus.ACTIVE);
            case FACULTY -> timetableService.getActiveFacultyTimetable(currentUser.getId());
            case STUDENT -> timetableService.getActiveStudentTimetable(currentUser.getId(), currentUser.getCohortId());
        };

        String format = req.getParameter("format");
        resp.setCharacterEncoding("UTF-8");

        if ("json".equalsIgnoreCase(format)) {
            resp.setContentType("application/json");
            PrintWriter out = resp.getWriter();
            StringBuilder sb = new StringBuilder("[\n");
            for (int i = 0; i < entries.size(); i++) {
                TimetableEntry e = entries.get(i);
                sb.append("  {")
                  .append("\"day\":\"").append(e.getDayOfWeek()).append("\",")
                  .append("\"startTime\":\"").append(e.getStartTime()).append("\",")
                  .append("\"endTime\":\"").append(e.getEndTime()).append("\",")
                  .append("\"courseCode\":\"").append(esc(e.getCourse().getCode())).append("\",")
                  .append("\"courseName\":\"").append(esc(e.getCourse().getName())).append("\",")
                  .append("\"faculty\":\"").append(esc(e.getFaculty().getFullName())).append("\",")
                  .append("\"room\":\"").append(esc(e.getClassroom().getRoomCode())).append("\",")
                  .append("\"cohort\":\"").append(esc(e.getCohort().getCode())).append("\"")
                  .append("}");
                if (i < entries.size() - 1) {
                    sb.append(',');
                }
                sb.append('\n');
            }
            sb.append(']');
            out.write(sb.toString());
            out.flush();
            return;
        }

        resp.setContentType(icalExporter.getContentType());
        resp.setHeader("Content-Disposition", "attachment; filename=edutime-schedule." + icalExporter.getFileExtension());
        PrintWriter out = resp.getWriter();
        out.write(icalExporter.export(entries));
        out.flush();
    }

    private String esc(String val) {
        return val == null ? "" : val.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
