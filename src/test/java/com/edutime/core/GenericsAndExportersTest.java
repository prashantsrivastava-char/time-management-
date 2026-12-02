package com.edutime.core;

import com.edutime.core.contract.SchedulableResource;
import com.edutime.core.export.CsvAttendanceExporter;
import com.edutime.core.export.IcalTimetableExporter;
import com.edutime.core.export.JsonAttendanceExporter;
import com.edutime.core.generics.CollectionStatsUtils;
import com.edutime.core.generics.GroupedScheduleIndex;
import com.edutime.entity.*;
import com.edutime.entity.base.BaseAuditableEntity;
import com.edutime.entity.enums.AttendanceStatus;
import com.edutime.entity.enums.Role;
import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class GenericsAndExportersTest {

    @Test
    void shouldDemonstratePolymorphismAndInheritanceAcrossEntities() {
        Department dept = new Department();
        dept.setCode("CSE");
        dept.setName("Computer Science");

        Classroom room = new Classroom();
        room.setId(1L);
        room.setRoomCode("LH-101");
        room.setBuilding("Block A");
        room.setCapacity(60);

        Cohort cohort = new Cohort();
        cohort.setId(2L);
        cohort.setCode("CSE-Y2-A");
        cohort.setName("Year 2 A");

        User faculty = new User();
        faculty.setId(3L);
        faculty.setInstitutionalId("FAC-101");
        faculty.setFullName("Dr. Priya Nair");
        faculty.setRole(Role.FACULTY);

        List<BaseAuditableEntity> auditable = List.of(dept, room, cohort, faculty);
        assertEquals(4, auditable.size());
        assertTrue(auditable.get(0).getSummaryLabel().contains("CSE"));

        List<SchedulableResource> resources = List.of(room, cohort, faculty);
        assertEquals(List.of("Classroom", "Student cohort", "Faculty"),
                resources.stream().map(SchedulableResource::getResourceType).toList());
    }

    @Test
    void shouldGroupAndSummarizeUsingGenericsAndCollections() {
        TimetableEntry t1 = new TimetableEntry();
        t1.setDayOfWeek(DayOfWeek.WEDNESDAY);
        t1.setStartTime(LocalTime.of(11, 0));

        TimetableEntry t2 = new TimetableEntry();
        t2.setDayOfWeek(DayOfWeek.MONDAY);
        t2.setStartTime(LocalTime.of(14, 0));

        TimetableEntry t3 = new TimetableEntry();
        t3.setDayOfWeek(DayOfWeek.MONDAY);
        t3.setStartTime(LocalTime.of(9, 0));

        GroupedScheduleIndex<DayOfWeek, TimetableEntry> index = GroupedScheduleIndex.indexAll(
                List.of(t1, t2, t3),
                TimetableEntry::getDayOfWeek,
                Comparator.comparing(TimetableEntry::getStartTime)
        );

        assertEquals(3, index.totalItems());
        assertEquals(LocalTime.of(9, 0), index.getBucket(DayOfWeek.MONDAY).get(0).getStartTime());
        assertEquals(80.0, CollectionStatsUtils.average(List.of(70, 80, 90)));

        Map<String, Long> freq = CollectionStatsUtils.frequencyMap(List.of(t1, t2, t3), e -> e.getDayOfWeek().name());
        assertEquals(2L, freq.get("MONDAY"));
        assertEquals(1L, freq.get("WEDNESDAY"));
    }

    @Test
    void shouldExportAttendanceAndTimetablePolymorphically() {
        Course course = new Course();
        course.setCode("CS201");
        course.setName("Data Structures");

        User faculty = new User();
        faculty.setFullName("Dr. Priya Nair");

        Classroom room = new Classroom();
        room.setRoomCode("LH-101");
        room.setBuilding("Main");

        Cohort cohort = new Cohort();
        cohort.setCode("CSE-Y2-A");

        TimetableEntry tt = new TimetableEntry();
        tt.setId(42L);
        tt.setCourse(course);
        tt.setFaculty(faculty);
        tt.setClassroom(room);
        tt.setCohort(cohort);
        tt.setDayOfWeek(DayOfWeek.MONDAY);
        tt.setStartTime(LocalTime.of(9, 0));
        tt.setEndTime(LocalTime.of(10, 30));

        ClassSession session = new ClassSession();
        session.setTimetableEntry(tt);
        session.setSessionDate(LocalDate.of(2026, 12, 2));

        User student = new User();
        student.setInstitutionalId("STU-001");
        student.setFullName("Aarav");

        AttendanceRecord ar = new AttendanceRecord();
        ar.setClassSession(session);
        ar.setStudent(student);
        ar.setStatus(AttendanceStatus.PRESENT);
        ar.setRemarks("=FormulaTest");
        ar.setUpdatedAt(LocalDateTime.of(2026, 12, 2, 10, 0));

        CsvAttendanceExporter csvExporter = new CsvAttendanceExporter();
        String csv = csvExporter.export(List.of(ar));
        assertTrue(csv.contains("'=FormulaTest"));

        JsonAttendanceExporter jsonExporter = new JsonAttendanceExporter();
        String json = jsonExporter.export(List.of(ar));
        assertTrue(json.contains("\"courseCode\":\"CS201\""));

        IcalTimetableExporter icalExporter = new IcalTimetableExporter();
        String ics = icalExporter.export(List.of(tt));
        assertTrue(ics.contains("BEGIN:VCALENDAR"));
        assertTrue(ics.contains("SUMMARY:CS201 - Data Structures"));
    }
}
