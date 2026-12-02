package com.edutime.repository;

import com.edutime.entity.Course;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface CourseRepository extends JpaRepository<Course, Long> {
    Optional<Course> findByCodeIgnoreCase(String code);
    boolean existsByCodeIgnoreCase(String code);
    boolean existsByCodeIgnoreCaseAndIdNot(String code, Long id);
    long countByActiveTrue();

    @EntityGraph(attributePaths = {"department"})
    List<Course> findAllByOrderByCodeAsc();

    @EntityGraph(attributePaths = {"department"})
    List<Course> findByActiveTrueOrderByCodeAsc();

    @EntityGraph(attributePaths = {"department"})
    @Query("""
            SELECT c FROM Course c
            WHERE (:departmentId IS NULL OR c.department.id = :departmentId)
              AND (:keyword IS NULL OR :keyword = ''
                   OR LOWER(c.code) LIKE LOWER(CONCAT('%', :keyword, '%'))
                   OR LOWER(c.name) LIKE LOWER(CONCAT('%', :keyword, '%')))
            ORDER BY c.code ASC
            """)
    List<Course> searchCourses(@Param("departmentId") Long departmentId, @Param("keyword") String keyword);
}
