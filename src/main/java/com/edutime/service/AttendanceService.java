package com.edutime.service;

import com.edutime.config.AppProperties;
import com.edutime.dto.AttendanceSubmissionDto;
import com.edutime.dto.CourseAttendanceSummaryDto;
import com.edutime.dto.LowAttendanceStudentDto;
import com.edutime.entity.*;
import com.edutime.entity.enums.AttendanceStatus;
import com.edutime.entity.enums.Role;
import com.edutime.exception.BusinessValidationException;
import com.edutime.exception.ResourceNotFoundException;
import com.edutime.exception.UnauthorizedOperationException;
import com.edutime.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class AttendanceService {

    private final TimetableEntryRepository timetableEntryRepository;
    private final ClassSessionRepository classSessionRepository;
    private final AttendanceRecordRepository attendanceRecordRepository;
    private final StudentEnrollmentRepository studentEnrollmentRepository;
    private final UserRepository userRepository;
    private final AppProperties appProperties;
    private final AuditLogService auditLogService;

    public AttendanceService(TimetableEntryRepository timetableEntryRepository,
                             ClassSessionRepository classSessionRepository,
                             AttendanceRecordRepository attendanceRecordRepository,
                             StudentEnrollmentRepository studentEnrollmentRepository,
                             UserRepository userRepository,
                             AppProperties appProperties,
                             AuditLogService auditLogService) {
        this.timetableEntryRepository = timetableEntryRepository;
        this.classSessionRepository = classSessionRepository;
        this.attendanceRecordRepository = attendanceRecordRepository;
        this.studentEnrollmentRepository = studentEnrollmentRepository;
        this.userRepository = userRepository;
        this.appProperties = appProperties;
        this.auditLogService = auditLogService;
    }

    @Transactional(readOnly = true)
    public AttendanceSubmissionDto prepareAttendanceSheet(Long timetableEntryId, LocalDate sessionDate, Long facultyId) {
        TimetableEntry entry = getAuthorizedTimetableEntry(timetableEntryId, facultyId);
        LocalDate effectiveDate = sessionDate != null ? sessionDate : LocalDate.now();

        List<StudentEnrollment> roster = studentEnrollmentRepository.findEligibleRoster(
                entry.getCourse().getId(), entry.getCohort().getId());

        Optional<ClassSession> existingSession = classSessionRepository
                .findByTimetableEntryIdAndSessionDate(timetableEntryId, effectiveDate);

        Map<Long, AttendanceRecord> existingByStudent = existingSession
                .map(cs -> attendanceRecordRepository.findByClassSessionIdOrderByStudentFullNameAsc(cs.getId())
                        .stream()
                        .collect(Collectors.toMap(ar -> ar.getStudent().getId(), ar -> ar)))
                .orElse(Collections.emptyMap());

        AttendanceSubmissionDto dto = new AttendanceSubmissionDto();
        dto.setTimetableEntryId(timetableEntryId);
        dto.setSessionDate(effectiveDate);
        dto.setTopic(existingSession.map(ClassSession::getTopic).orElse(""));

        List<AttendanceSubmissionDto.StudentAttendanceEntry> items = new ArrayList<>();
        Set<Long> seenStudentIds = new HashSet<>();

        for (StudentEnrollment enrollment : roster) {
            User student = enrollment.getStudent();
            seenStudentIds.add(student.getId());
            AttendanceRecord existing = existingByStudent.get(student.getId());
            AttendanceSubmissionDto.StudentAttendanceEntry item = new AttendanceSubmissionDto.StudentAttendanceEntry();
            item.setStudentId(student.getId());
            item.setInstitutionalId(student.getInstitutionalId());
            item.setStudentName(student.getFullName());
            item.setStatus(existing != null ? existing.getStatus() : AttendanceStatus.PRESENT);
            item.setRemarks(existing != null ? existing.getRemarks() : "");
            items.add(item);
        }

        // Preserve any student already recorded in the session even if cohort/enrollment changed later
        for (AttendanceRecord record : existingByStudent.values()) {
            User student = record.getStudent();
            if (!seenStudentIds.contains(student.getId())) {
                AttendanceSubmissionDto.StudentAttendanceEntry item = new AttendanceSubmissionDto.StudentAttendanceEntry();
                item.setStudentId(student.getId());
                item.setInstitutionalId(student.getInstitutionalId());
                item.setStudentName(student.getFullName());
                item.setStatus(record.getStatus());
                item.setRemarks(record.getRemarks());
                items.add(item);
            }
        }

        dto.setEntries(items);
        return dto;
    }

    @Transactional
    public ClassSession saveAttendance(AttendanceSubmissionDto dto, Long facultyId, String actorEmail, String actorRole) {
        if (dto.getSessionDate() == null) {
            throw new BusinessValidationException("Session date is required.");
        }
        TimetableEntry entry = getAuthorizedTimetableEntry(dto.getTimetableEntryId(), facultyId);
        User faculty = userRepository.findById(facultyId)
                .orElseThrow(() -> new ResourceNotFoundException("Faculty account not found."));

        Set<Long> submittedStudentIds = new HashSet<>();
        for (AttendanceSubmissionDto.StudentAttendanceEntry item : dto.getEntries()) {
            if (!submittedStudentIds.add(item.getStudentId())) {
                throw new BusinessValidationException("Duplicate student entry detected in attendance submission.");
            }
        }

        ClassSession session = classSessionRepository
                .findByTimetableEntryIdAndSessionDate(entry.getId(), dto.getSessionDate())
                .orElseGet(() -> {
                    ClassSession cs = new ClassSession();
                    cs.setTimetableEntry(entry);
                    cs.setSessionDate(dto.getSessionDate());
                    cs.setRecordedBy(faculty);
                    return cs;
                });

        session.setTopic(dto.getTopic() != null ? dto.getTopic().trim() : null);
        ClassSession savedSession = classSessionRepository.save(session);

        Map<Long, AttendanceRecord> existingByStudent = attendanceRecordRepository
                .findByClassSessionIdOrderByStudentFullNameAsc(savedSession.getId())
                .stream()
                .collect(Collectors.toMap(ar -> ar.getStudent().getId(), ar -> ar));

        int createdCount = 0;
        int updatedCount = 0;

        for (AttendanceSubmissionDto.StudentAttendanceEntry item : dto.getEntries()) {
            User student = userRepository.findById(item.getStudentId())
                    .orElseThrow(() -> new BusinessValidationException("Student not found with ID: " + item.getStudentId()));
            if (student.getRole() != Role.STUDENT) {
                throw new BusinessValidationException("Attendance can only be recorded for student accounts.");
            }

            AttendanceRecord record = existingByStudent.get(student.getId());
            if (record == null) {
                record = new AttendanceRecord();
                record.setClassSession(savedSession);
                record.setStudent(student);
                record.setMarkedBy(faculty);
                record.setUpdatedBy(faculty);
                record.setStatus(item.getStatus());
                record.setRemarks(item.getRemarks() != null ? item.getRemarks().trim() : null);
                attendanceRecordRepository.save(record);
                createdCount++;
            } else {
                boolean changed = record.getStatus() != item.getStatus()
                        || !Objects.equals(record.getRemarks(), item.getRemarks() != null ? item.getRemarks().trim() : null);
                record.setStatus(item.getStatus());
                record.setRemarks(item.getRemarks() != null ? item.getRemarks().trim() : null);
                record.setUpdatedBy(faculty);
                attendanceRecordRepository.save(record);
                if (changed) {
                    updatedCount++;
                }
            }
        }

        auditLogService.record(actorEmail, actorRole, "SAVE_ATTENDANCE", "ClassSession", savedSession.getId(),
                entry.getCourse().getCode() + " (" + dto.getSessionDate() + "): created=" + createdCount + ", updated=" + updatedCount);
        return savedSession;
    }

    @Transactional(readOnly = true)
    public TimetableEntry getAuthorizedTimetableEntry(Long timetableEntryId, Long facultyId) {
        TimetableEntry entry = timetableEntryRepository.findWithDetailsById(timetableEntryId)
                .orElseThrow(() -> new ResourceNotFoundException("Scheduled class not found."));
        if (!entry.getFaculty().getId().equals(facultyId)) {
            throw new UnauthorizedOperationException("You are only authorized to manage attendance for your own assigned classes.");
        }
        return entry;
    }

    @Transactional(readOnly = true)
    public List<ClassSession> getFacultySessions(Long facultyId, Long courseId, LocalDate startDate, LocalDate endDate) {
        return classSessionRepository.findFacultySessions(facultyId, courseId, startDate, endDate);
    }

    @Transactional(readOnly = true)
    public ClassSession getAuthorizedSession(Long sessionId, Long facultyId) {
        ClassSession session = classSessionRepository.findWithDetailsById(sessionId)
                .orElseThrow(() -> new ResourceNotFoundException("Attendance session not found."));
        if (!session.getTimetableEntry().getFaculty().getId().equals(facultyId)) {
            throw new UnauthorizedOperationException("You are only authorized to view attendance sessions for your assigned classes.");
        }
        return session;
    }

    @Transactional(readOnly = true)
    public List<AttendanceRecord> getSessionRecords(Long sessionId) {
        return attendanceRecordRepository.findByClassSessionIdOrderByStudentFullNameAsc(sessionId);
    }

    @Transactional(readOnly = true)
    public List<AttendanceRecord> getStudentAttendanceHistory(Long studentId, Long courseId, LocalDate startDate, LocalDate endDate) {
        return attendanceRecordRepository.findStudentAttendanceHistory(studentId, courseId, startDate, endDate);
    }

    @Transactional(readOnly = true)
    public List<CourseAttendanceSummaryDto> getStudentCourseSummaries(Long studentId) {
        List<StudentEnrollment> enrollments = studentEnrollmentRepository.findByStudentIdAndActiveTrueOrderByCourseCodeAsc(studentId);
        List<AttendanceRecord> records = attendanceRecordRepository.findStudentAttendanceHistory(studentId, null, null, null);
        Map<Long, List<AttendanceRecord>> recordsByCourse = records.stream()
                .collect(Collectors.groupingBy(ar -> ar.getClassSession().getTimetableEntry().getCourse().getId()));

        List<CourseAttendanceSummaryDto> summaries = new ArrayList<>();
        for (StudentEnrollment enrollment : enrollments) {
            Course course = enrollment.getCourse();
            List<AttendanceRecord> courseRecords = recordsByCourse.getOrDefault(course.getId(), List.of());
            summaries.add(buildCourseSummary(course, courseRecords));
        }
        return summaries;
    }

    @Transactional(readOnly = true)
    public double calculateOverallStudentPercentage(List<CourseAttendanceSummaryDto> summaries) {
        long totalSessions = summaries.stream().mapToLong(CourseAttendanceSummaryDto::getTotalRecordedSessions).sum();
        long attendedSessions = summaries.stream().mapToLong(CourseAttendanceSummaryDto::getAttendedSessions).sum();
        return calculatePercentage(attendedSessions, totalSessions);
    }

    public CourseAttendanceSummaryDto buildCourseSummary(Course course, List<AttendanceRecord> records) {
        long present = records.stream().filter(r -> r.getStatus() == AttendanceStatus.PRESENT).count();
        long late = records.stream().filter(r -> r.getStatus() == AttendanceStatus.LATE).count();
        long absent = records.stream().filter(r -> r.getStatus() == AttendanceStatus.ABSENT).count();
        long total = records.size();
        long attended = appProperties.getAttendance().isCountLateAsPresent() ? (present + late) : present;
        double percentage = calculatePercentage(attended, total);
        boolean below = total > 0 && percentage < appProperties.getAttendance().getMinimumPercentage();

        CourseAttendanceSummaryDto dto = new CourseAttendanceSummaryDto();
        dto.setCourseId(course.getId());
        dto.setCourseCode(course.getCode());
        dto.setCourseName(course.getName());
        dto.setDepartmentName(course.getDepartment() != null ? course.getDepartment().getName() : "");
        dto.setPresentCount(present);
        dto.setLateCount(late);
        dto.setAbsentCount(absent);
        dto.setTotalRecordedSessions(total);
        dto.setAttendedSessions(attended);
        dto.setAttendancePercentage(percentage);
        dto.setBelowThreshold(below);
        return dto;
    }

    public double calculatePercentage(long attendedSessions, long totalRecordedSessions) {
        if (totalRecordedSessions <= 0) {
            return 0.0;
        }
        double raw = (attendedSessions * 100.0) / totalRecordedSessions;
        return Math.round(raw * 100.0) / 100.0;
    }

    @Transactional(readOnly = true)
    public List<LowAttendanceStudentDto> findLowAttendanceStudents(Long courseId, Long facultyId, Double customThreshold) {
        double threshold = customThreshold != null ? customThreshold : appProperties.getAttendance().getMinimumPercentage();
        List<AttendanceRecord> records = attendanceRecordRepository.searchAttendanceRecords(courseId, null, facultyId, null, null);

        Map<String, List<AttendanceRecord>> grouped = records.stream()
                .collect(Collectors.groupingBy(ar -> ar.getStudent().getId() + ":" + ar.getClassSession().getTimetableEntry().getCourse().getId()));

        List<LowAttendanceStudentDto> lowList = new ArrayList<>();
        for (List<AttendanceRecord> group : grouped.values()) {
            if (group.isEmpty()) {
                continue;
            }
            AttendanceRecord sample = group.get(0);
            User student = sample.getStudent();
            Course course = sample.getClassSession().getTimetableEntry().getCourse();
            long present = group.stream().filter(r -> r.getStatus() == AttendanceStatus.PRESENT).count();
            long late = group.stream().filter(r -> r.getStatus() == AttendanceStatus.LATE).count();
            long attended = appProperties.getAttendance().isCountLateAsPresent() ? (present + late) : present;
            long total = group.size();
            double pct = calculatePercentage(attended, total);
            if (total > 0 && pct < threshold) {
                LowAttendanceStudentDto dto = new LowAttendanceStudentDto();
                dto.setStudentId(student.getId());
                dto.setInstitutionalId(student.getInstitutionalId());
                dto.setStudentName(student.getFullName());
                dto.setEmail(student.getEmail());
                dto.setCourseCode(course.getCode());
                dto.setCourseName(course.getName());
                dto.setAttendedSessions(attended);
                dto.setTotalSessions(total);
                dto.setAttendancePercentage(pct);
                lowList.add(dto);
            }
        }
        lowList.sort(Comparator.comparingDouble(LowAttendanceStudentDto::getAttendancePercentage));
        return lowList;
    }

    public double getMinimumThreshold() {
        return appProperties.getAttendance().getMinimumPercentage();
    }

    public boolean isLateCountedAsPresent() {
        return appProperties.getAttendance().isCountLateAsPresent();
    }
}
