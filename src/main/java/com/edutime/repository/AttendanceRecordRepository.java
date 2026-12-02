package com.edutime.repository;

import com.edutime.entity.AttendanceRecord;
import com.edutime.entity.enums.AttendanceStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface AttendanceRecordRepository extends JpaRepository<AttendanceRecord, Long> {

    @EntityGraph(attributePaths = {"student", "student.cohort", "markedBy", "updatedBy"})
    List<AttendanceRecord> findByClassSessionIdOrderByStudentFullNameAsc(Long classSessionId);

    Optional<AttendanceRecord> findByClassSessionIdAndStudentId(Long classSessionId, Long studentId);

    @Query("""
            SELECT ar FROM AttendanceRecord ar
            JOIN FETCH ar.classSession cs
            JOIN FETCH cs.timetableEntry tt
            JOIN FETCH tt.course c
            JOIN FETCH c.department d
            JOIN FETCH tt.faculty f
            JOIN FETCH ar.student s
            JOIN FETCH ar.updatedBy ub
            WHERE s.id = :studentId
              AND (:courseId IS NULL OR c.id = :courseId)
              AND (:startDate IS NULL OR cs.sessionDate >= :startDate)
              AND (:endDate IS NULL OR cs.sessionDate <= :endDate)
            ORDER BY cs.sessionDate DESC, tt.startTime DESC
            """)
    List<AttendanceRecord> findStudentAttendanceHistory(@Param("studentId") Long studentId,
                                                        @Param("courseId") Long courseId,
                                                        @Param("startDate") LocalDate startDate,
                                                        @Param("endDate") LocalDate endDate);

    @Query("""
            SELECT ar FROM AttendanceRecord ar
            JOIN FETCH ar.classSession cs
            JOIN FETCH cs.timetableEntry tt
            JOIN FETCH tt.course c
            JOIN FETCH tt.faculty f
            JOIN FETCH ar.student s
            JOIN FETCH ar.updatedBy ub
            WHERE (:courseId IS NULL OR c.id = :courseId)
              AND (:studentId IS NULL OR s.id = :studentId)
              AND (:facultyId IS NULL OR f.id = :facultyId)
              AND (:startDate IS NULL OR cs.sessionDate >= :startDate)
              AND (:endDate IS NULL OR cs.sessionDate <= :endDate)
            ORDER BY cs.sessionDate DESC, tt.startTime DESC, s.fullName ASC
            """)
    List<AttendanceRecord> searchAttendanceRecords(@Param("courseId") Long courseId,
                                                   @Param("studentId") Long studentId,
                                                   @Param("facultyId") Long facultyId,
                                                   @Param("startDate") LocalDate startDate,
                                                   @Param("endDate") LocalDate endDate);

    @EntityGraph(attributePaths = {"classSession", "classSession.timetableEntry", "classSession.timetableEntry.course", "student", "updatedBy"})
    List<AttendanceRecord> findTop10ByClassSessionTimetableEntryFacultyIdOrderByUpdatedAtDesc(Long facultyId);

    @EntityGraph(attributePaths = {"classSession", "classSession.timetableEntry", "classSession.timetableEntry.course", "student", "updatedBy"})
    List<AttendanceRecord> findTop10ByOrderByUpdatedAtDesc();

    long countByStatus(AttendanceStatus status);
    boolean existsByStudentId(Long studentId);
}
