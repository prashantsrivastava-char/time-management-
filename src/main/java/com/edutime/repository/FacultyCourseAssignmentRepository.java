package com.edutime.repository;

import com.edutime.entity.FacultyCourseAssignment;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface FacultyCourseAssignmentRepository extends JpaRepository<FacultyCourseAssignment, Long> {

    @EntityGraph(attributePaths = {"faculty", "course", "course.department"})
    List<FacultyCourseAssignment> findByFacultyIdAndActiveTrueOrderByCourseCodeAsc(Long facultyId);

    @EntityGraph(attributePaths = {"faculty", "course", "course.department"})
    List<FacultyCourseAssignment> findAllByOrderByAssignedAtDesc();

    Optional<FacultyCourseAssignment> findByFacultyIdAndCourseId(Long facultyId, Long courseId);
    boolean existsByFacultyIdAndCourseIdAndActiveTrue(Long facultyId, Long courseId);
    boolean existsByFacultyId(Long facultyId);
    boolean existsByCourseId(Long courseId);
}
