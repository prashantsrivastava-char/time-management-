package com.edutime.repository;

import com.edutime.entity.TimetableEntry;
import com.edutime.entity.enums.TimetableStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface TimetableEntryRepository extends JpaRepository<TimetableEntry, Long> {

    @EntityGraph(attributePaths = {"course", "course.department", "faculty", "classroom", "cohort"})
    Optional<TimetableEntry> findWithDetailsById(Long id);

    @EntityGraph(attributePaths = {"course", "course.department", "faculty", "classroom", "cohort"})
    List<TimetableEntry> findByStatusOrderByDayOfWeekAscStartTimeAsc(TimetableStatus status);

    @EntityGraph(attributePaths = {"course", "course.department", "faculty", "classroom", "cohort"})
    List<TimetableEntry> findByFacultyIdAndStatusOrderByDayOfWeekAscStartTimeAsc(Long facultyId, TimetableStatus status);

    @EntityGraph(attributePaths = {"course", "course.department", "faculty", "classroom", "cohort"})
    List<TimetableEntry> findByDayOfWeekAndStatusOrderByStartTimeAsc(DayOfWeek dayOfWeek, TimetableStatus status);

    long countByDayOfWeekAndStatus(DayOfWeek dayOfWeek, TimetableStatus status);

    @Query("""
            SELECT tt FROM TimetableEntry tt
            JOIN FETCH tt.course c
            JOIN FETCH c.department d
            JOIN FETCH tt.faculty f
            JOIN FETCH tt.classroom cl
            JOIN FETCH tt.cohort co
            WHERE tt.status = :status
              AND tt.dayOfWeek = :dayOfWeek
              AND tt.startTime < :endTime
              AND tt.endTime > :startTime
              AND (:excludeId IS NULL OR tt.id <> :excludeId)
              AND (f.id = :facultyId OR cl.id = :classroomId OR co.id = :cohortId)
            ORDER BY tt.startTime ASC
            """)
    List<TimetableEntry> findOverlappingConflicts(@Param("status") TimetableStatus status,
                                                  @Param("dayOfWeek") DayOfWeek dayOfWeek,
                                                  @Param("startTime") LocalTime startTime,
                                                  @Param("endTime") LocalTime endTime,
                                                  @Param("facultyId") Long facultyId,
                                                  @Param("classroomId") Long classroomId,
                                                  @Param("cohortId") Long cohortId,
                                                  @Param("excludeId") Long excludeId);

    @Query("""
            SELECT tt FROM TimetableEntry tt
            JOIN FETCH tt.course c
            JOIN FETCH c.department d
            JOIN FETCH tt.faculty f
            JOIN FETCH tt.classroom cl
            JOIN FETCH tt.cohort co
            WHERE (:departmentId IS NULL OR d.id = :departmentId)
              AND (:courseId IS NULL OR c.id = :courseId)
              AND (:facultyId IS NULL OR f.id = :facultyId)
              AND (:classroomId IS NULL OR cl.id = :classroomId)
              AND (:cohortId IS NULL OR co.id = :cohortId)
              AND (:dayOfWeek IS NULL OR tt.dayOfWeek = :dayOfWeek)
              AND (:status IS NULL OR tt.status = :status)
            ORDER BY tt.dayOfWeek ASC, tt.startTime ASC
            """)
    List<TimetableEntry> searchTimetable(@Param("departmentId") Long departmentId,
                                         @Param("courseId") Long courseId,
                                         @Param("facultyId") Long facultyId,
                                         @Param("classroomId") Long classroomId,
                                         @Param("cohortId") Long cohortId,
                                         @Param("dayOfWeek") DayOfWeek dayOfWeek,
                                         @Param("status") TimetableStatus status);

    @Query("""
            SELECT tt FROM TimetableEntry tt
            JOIN FETCH tt.course c
            JOIN FETCH c.department d
            JOIN FETCH tt.faculty f
            JOIN FETCH tt.classroom cl
            JOIN FETCH tt.cohort co
            WHERE tt.status = com.edutime.entity.enums.TimetableStatus.ACTIVE
              AND c.id IN :courseIds
              AND (:cohortId IS NULL OR co.id = :cohortId)
            ORDER BY tt.dayOfWeek ASC, tt.startTime ASC
            """)
    List<TimetableEntry> findActiveForStudent(@Param("courseIds") Collection<Long> courseIds,
                                              @Param("cohortId") Long cohortId);

    boolean existsByFacultyId(Long facultyId);
    boolean existsByClassroomId(Long classroomId);
    boolean existsByCohortId(Long cohortId);
    boolean existsByCourseId(Long courseId);
}
