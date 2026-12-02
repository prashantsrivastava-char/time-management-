package com.edutime.service;

import com.edutime.core.generics.GroupedScheduleIndex;
import com.edutime.core.rules.ClassroomConflictRule;
import com.edutime.core.rules.CohortConflictRule;
import com.edutime.core.rules.ConflictRule;
import com.edutime.core.rules.FacultyConflictRule;
import com.edutime.dto.TimetableEntryFormDto;
import com.edutime.entity.*;
import com.edutime.entity.enums.Role;
import com.edutime.entity.enums.TimetableStatus;
import com.edutime.exception.BusinessValidationException;
import com.edutime.exception.ResourceNotFoundException;
import com.edutime.exception.SchedulingConflictException;
import com.edutime.repository.*;
import com.edutime.service.concurrency.AsyncTelemetryAndTaskService;
import com.edutime.service.concurrency.SchedulingLockManager;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.*;

@Service
public class TimetableService {

    public static final List<DayOfWeek> ACADEMIC_DAYS = List.of(
            DayOfWeek.MONDAY,
            DayOfWeek.TUESDAY,
            DayOfWeek.WEDNESDAY,
            DayOfWeek.THURSDAY,
            DayOfWeek.FRIDAY,
            DayOfWeek.SATURDAY
    );

    private final TimetableEntryRepository timetableRepository;
    private final CourseRepository courseRepository;
    private final UserRepository userRepository;
    private final ClassroomRepository classroomRepository;
    private final CohortRepository cohortRepository;
    private final StudentEnrollmentRepository studentEnrollmentRepository;
    private final AuditLogService auditLogService;
    private final List<ConflictRule> conflictRules;
    private final SchedulingLockManager lockManager;
    private final AsyncTelemetryAndTaskService telemetryService;

    @Autowired
    public TimetableService(TimetableEntryRepository timetableRepository,
                            CourseRepository courseRepository,
                            UserRepository userRepository,
                            ClassroomRepository classroomRepository,
                            CohortRepository cohortRepository,
                            StudentEnrollmentRepository studentEnrollmentRepository,
                            AuditLogService auditLogService,
                            List<ConflictRule> conflictRules,
                            SchedulingLockManager lockManager,
                            AsyncTelemetryAndTaskService telemetryService) {
        this.timetableRepository = timetableRepository;
        this.courseRepository = courseRepository;
        this.userRepository = userRepository;
        this.classroomRepository = classroomRepository;
        this.cohortRepository = cohortRepository;
        this.studentEnrollmentRepository = studentEnrollmentRepository;
        this.auditLogService = auditLogService;
        this.conflictRules = (conflictRules != null && !conflictRules.isEmpty())
                ? conflictRules
                : List.of(new FacultyConflictRule(), new ClassroomConflictRule(), new CohortConflictRule());
        this.lockManager = lockManager != null ? lockManager : new SchedulingLockManager();
        this.telemetryService = telemetryService != null ? telemetryService : new AsyncTelemetryAndTaskService();
    }

    @Transactional(readOnly = true)
    public List<TimetableEntry> searchTimetable(Long departmentId, Long courseId, Long facultyId,
                                                Long classroomId, Long cohortId, DayOfWeek dayOfWeek,
                                                TimetableStatus status) {
        return timetableRepository.searchTimetable(departmentId, courseId, facultyId, classroomId, cohortId, dayOfWeek, status);
    }

    @Transactional(readOnly = true)
    public TimetableEntry getByIdWithDetails(Long id) {
        return timetableRepository.findWithDetailsById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Timetable entry not found with ID: " + id));
    }

    @Transactional(readOnly = true)
    public List<TimetableEntry> getActiveFacultyTimetable(Long facultyId) {
        return timetableRepository.findByFacultyIdAndStatusOrderByDayOfWeekAscStartTimeAsc(facultyId, TimetableStatus.ACTIVE);
    }

    @Transactional(readOnly = true)
    public List<TimetableEntry> getActiveStudentTimetable(Long studentId, Long cohortId) {
        List<StudentEnrollment> enrollments = studentEnrollmentRepository.findByStudentIdAndActiveTrueOrderByCourseCodeAsc(studentId);
        if (enrollments.isEmpty()) {
            return List.of();
        }
        List<Long> courseIds = enrollments.stream()
                .map(se -> se.getCourse().getId())
                .toList();
        return timetableRepository.findActiveForStudent(courseIds, cohortId);
    }

    @Transactional
    public TimetableEntry saveTimetableEntry(TimetableEntryFormDto dto, String actorEmail, String actorRole) {
        validateTimeRange(dto.getStartTime(), dto.getEndTime());

        Course course = courseRepository.findById(dto.getCourseId())
                .orElseThrow(() -> new BusinessValidationException("Selected course does not exist."));
        if (!course.isActive()) {
            throw new BusinessValidationException("Cannot schedule an inactive course (" + course.getCode() + ").");
        }

        User faculty = userRepository.findById(dto.getFacultyId())
                .orElseThrow(() -> new BusinessValidationException("Selected faculty member does not exist."));
        if (faculty.getRole() != Role.FACULTY || !faculty.isActive()) {
            throw new BusinessValidationException("Assigned instructor must be an active faculty member.");
        }

        Classroom classroom = classroomRepository.findById(dto.getClassroomId())
                .orElseThrow(() -> new BusinessValidationException("Selected classroom does not exist."));
        if (!classroom.isActive()) {
            throw new BusinessValidationException("Selected classroom (" + classroom.getRoomCode() + ") is inactive.");
        }

        Cohort cohort = cohortRepository.findById(dto.getCohortId())
                .orElseThrow(() -> new BusinessValidationException("Selected student cohort does not exist."));
        if (!cohort.isActive()) {
            throw new BusinessValidationException("Selected student cohort (" + cohort.getCode() + ") is inactive.");
        }

        TimetableStatus targetStatus = dto.getStatus() != null ? dto.getStatus() : TimetableStatus.ACTIVE;

        TimetableEntry saved = lockManager.executeWithDayLock(dto.getDayOfWeek(), () -> {
            if (targetStatus == TimetableStatus.ACTIVE) {
                checkForConflicts(dto.getId(), dto.getDayOfWeek(), dto.getStartTime(), dto.getEndTime(),
                        faculty.getId(), classroom.getId(), cohort.getId());
            }

            boolean isNew = dto.getId() == null;
            TimetableEntry entry = isNew
                    ? new TimetableEntry()
                    : timetableRepository.findById(dto.getId())
                        .orElseThrow(() -> new ResourceNotFoundException("Timetable entry not found."));

            entry.setCourse(course);
            entry.setFaculty(faculty);
            entry.setClassroom(classroom);
            entry.setCohort(cohort);
            entry.setDayOfWeek(dto.getDayOfWeek());
            entry.setStartTime(dto.getStartTime());
            entry.setEndTime(dto.getEndTime());
            entry.setStatus(targetStatus);
            entry.setAcademicTerm(dto.getAcademicTerm() != null && !dto.getAcademicTerm().isBlank()
                    ? dto.getAcademicTerm().trim()
                    : cohort.getAcademicTerm());
            entry.setNotes(dto.getNotes() != null ? dto.getNotes().trim() : null);

            TimetableEntry persisted = timetableRepository.save(entry);
            auditLogService.record(actorEmail, actorRole, isNew ? "CREATE_TIMETABLE" : "UPDATE_TIMETABLE",
                    "TimetableEntry", persisted.getId(),
                    course.getCode() + " | " + dto.getDayOfWeek() + " " + dto.getStartTime() + "-" + dto.getEndTime()
                            + " | Room " + classroom.getRoomCode() + " | Cohort " + cohort.getCode());
            telemetryService.submitBackgroundEvent("Scheduled " + course.getCode() + " on " + dto.getDayOfWeek());
            return persisted;
        });
        return saved;
    }

    @Transactional
    public TimetableEntry cancelEntry(Long id, String actorEmail, String actorRole) {
        TimetableEntry entry = timetableRepository.findWithDetailsById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Timetable entry not found."));
        entry.setStatus(TimetableStatus.CANCELLED);
        TimetableEntry saved = timetableRepository.save(entry);
        auditLogService.record(actorEmail, actorRole, "CANCEL_TIMETABLE", "TimetableEntry", saved.getId(),
                "Cancelled " + saved.getCourse().getCode() + " on " + saved.getDayOfWeek()
                        + " " + saved.getStartTime() + "-" + saved.getEndTime());
        return saved;
    }

    @Transactional
    public TimetableEntry restoreEntry(Long id, String actorEmail, String actorRole) {
        TimetableEntry entry = timetableRepository.findWithDetailsById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Timetable entry not found."));
        checkForConflicts(entry.getId(), entry.getDayOfWeek(), entry.getStartTime(), entry.getEndTime(),
                entry.getFaculty().getId(), entry.getClassroom().getId(), entry.getCohort().getId());
        entry.setStatus(TimetableStatus.ACTIVE);
        TimetableEntry saved = timetableRepository.save(entry);
        auditLogService.record(actorEmail, actorRole, "RESTORE_TIMETABLE", "TimetableEntry", saved.getId(),
                "Restored " + saved.getCourse().getCode() + " on " + saved.getDayOfWeek()
                        + " " + saved.getStartTime() + "-" + saved.getEndTime());
        return saved;
    }

    public void validateTimeRange(LocalTime startTime, LocalTime endTime) {
        if (startTime == null || endTime == null) {
            throw new BusinessValidationException("Both start time and end time are required.");
        }
        if (!startTime.isBefore(endTime)) {
            throw new BusinessValidationException("Start time (" + startTime + ") must be strictly earlier than end time (" + endTime + ").");
        }
    }

    /**
     * Core scheduling conflict detector using polymorphic ConflictRule evaluators.
     * Overlap condition: existing.startTime < newEndTime AND existing.endTime > newStartTime.
     */
    public void checkForConflicts(Long excludeEntryId,
                                  DayOfWeek dayOfWeek,
                                  LocalTime newStartTime,
                                  LocalTime newEndTime,
                                  Long facultyId,
                                  Long classroomId,
                                  Long cohortId) {
        List<String> conflictMessages = evaluateConflictMessages(
                excludeEntryId, dayOfWeek, newStartTime, newEndTime, facultyId, classroomId, cohortId);
        telemetryService.recordConflictCheck(!conflictMessages.isEmpty());
        if (!conflictMessages.isEmpty()) {
            throw new SchedulingConflictException("Scheduling conflict detected: " + String.join("; ", conflictMessages) + ".");
        }
    }

    @Transactional(readOnly = true)
    public List<String> previewConflicts(Long excludeEntryId,
                                         DayOfWeek dayOfWeek,
                                         LocalTime newStartTime,
                                         LocalTime newEndTime,
                                         Long facultyId,
                                         Long classroomId,
                                         Long cohortId) {
        validateTimeRange(newStartTime, newEndTime);
        return evaluateConflictMessages(excludeEntryId, dayOfWeek, newStartTime, newEndTime, facultyId, classroomId, cohortId);
    }

    private List<String> evaluateConflictMessages(Long excludeEntryId,
                                                  DayOfWeek dayOfWeek,
                                                  LocalTime newStartTime,
                                                  LocalTime newEndTime,
                                                  Long facultyId,
                                                  Long classroomId,
                                                  Long cohortId) {
        List<TimetableEntry> overlapping = timetableRepository.findOverlappingConflicts(
                TimetableStatus.ACTIVE,
                dayOfWeek,
                newStartTime,
                newEndTime,
                facultyId,
                classroomId,
                cohortId,
                excludeEntryId
        );

        List<String> conflictMessages = new ArrayList<>();
        for (TimetableEntry existing : overlapping) {
            for (ConflictRule rule : conflictRules) {
                rule.detectConflict(facultyId, classroomId, cohortId, existing)
                        .ifPresent(conflictMessages::add);
            }
        }
        return conflictMessages;
    }

    public Map<DayOfWeek, List<TimetableEntry>> groupByWeekday(List<TimetableEntry> entries) {
        GroupedScheduleIndex<DayOfWeek, TimetableEntry> index = GroupedScheduleIndex.indexAll(
                entries,
                TimetableEntry::getDayOfWeek,
                Comparator.comparing(TimetableEntry::getStartTime)
        );
        Map<DayOfWeek, List<TimetableEntry>> grouped = new LinkedHashMap<>();
        for (DayOfWeek day : ACADEMIC_DAYS) {
            grouped.put(day, index.getBucket(day));
        }
        return grouped;
    }

    public TimetableEntryFormDto toFormDto(TimetableEntry entry) {
        TimetableEntryFormDto dto = new TimetableEntryFormDto();
        dto.setId(entry.getId());
        dto.setCourseId(entry.getCourse().getId());
        dto.setFacultyId(entry.getFaculty().getId());
        dto.setClassroomId(entry.getClassroom().getId());
        dto.setCohortId(entry.getCohort().getId());
        dto.setDayOfWeek(entry.getDayOfWeek());
        dto.setStartTime(entry.getStartTime());
        dto.setEndTime(entry.getEndTime());
        dto.setStatus(entry.getStatus());
        dto.setAcademicTerm(entry.getAcademicTerm());
        dto.setNotes(entry.getNotes());
        return dto;
    }
}
