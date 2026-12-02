package com.edutime.repository;

import com.edutime.entity.StudentEnrollment;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface StudentEnrollmentRepository extends JpaRepository<StudentEnrollment, Long> {

    @EntityGraph(attributePaths = {"student", "student.cohort", "course", "course.department"})
    List<StudentEnrollment> findByStudentIdAndActiveTrueOrderByCourseCodeAsc(Long studentId);

    @EntityGraph(attributePaths = {"student", "student.cohort", "course", "course.department"})
    List<StudentEnrollment> findByCourseIdAndActiveTrueOrderByStudentFullNameAsc(Long courseId);

    @EntityGraph(attributePaths = {"student", "course", "course.department"})
    List<StudentEnrollment> findAllByOrderByEnrolledAtDesc();

    Optional<StudentEnrollment> findByStudentIdAndCourseId(Long studentId, Long courseId);
    boolean existsByStudentIdAndCourseIdAndActiveTrue(Long studentId, Long courseId);
    boolean existsByStudentId(Long studentId);
    boolean existsByCourseId(Long courseId);

    @Query("""
            SELECT se FROM StudentEnrollment se
            JOIN FETCH se.student s
            LEFT JOIN FETCH s.cohort
            WHERE se.course.id = :courseId
              AND se.active = true
              AND s.active = true
              AND (s.cohort IS NULL OR s.cohort.id = :cohortId)
            ORDER BY s.fullName ASC
            """)
    List<StudentEnrollment> findEligibleRoster(@Param("courseId") Long courseId,
                                               @Param("cohortId") Long cohortId);
}
