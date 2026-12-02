package com.edutime.repository;

import com.edutime.entity.ClassSession;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface ClassSessionRepository extends JpaRepository<ClassSession, Long> {

    @EntityGraph(attributePaths = {"timetableEntry", "timetableEntry.course", "timetableEntry.faculty", "timetableEntry.classroom", "timetableEntry.cohort", "recordedBy"})
    Optional<ClassSession> findByTimetableEntryIdAndSessionDate(Long timetableEntryId, LocalDate sessionDate);

    @EntityGraph(attributePaths = {"timetableEntry", "timetableEntry.course", "timetableEntry.faculty", "timetableEntry.classroom", "timetableEntry.cohort", "recordedBy"})
    Optional<ClassSession> findWithDetailsById(Long id);

    @Query("""
            SELECT cs FROM ClassSession cs
            JOIN FETCH cs.timetableEntry tt
            JOIN FETCH tt.course c
            JOIN FETCH tt.faculty f
            JOIN FETCH tt.classroom cl
            JOIN FETCH tt.cohort co
            WHERE f.id = :facultyId
              AND (:courseId IS NULL OR c.id = :courseId)
              AND (:startDate IS NULL OR cs.sessionDate >= :startDate)
              AND (:endDate IS NULL OR cs.sessionDate <= :endDate)
            ORDER BY cs.sessionDate DESC, tt.startTime DESC
            """)
    List<ClassSession> findFacultySessions(@Param("facultyId") Long facultyId,
                                           @Param("courseId") Long courseId,
                                           @Param("startDate") LocalDate startDate,
                                           @Param("endDate") LocalDate endDate);

    boolean existsByTimetableEntryIdAndSessionDate(Long timetableEntryId, LocalDate sessionDate);
}
