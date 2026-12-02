package com.edutime.repository;

import com.edutime.entity.AcademicActivity;
import com.edutime.entity.enums.ActivityStatus;
import com.edutime.entity.enums.TargetAudience;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface AcademicActivityRepository extends JpaRepository<AcademicActivity, Long> {

    @EntityGraph(attributePaths = {"department", "createdBy"})
    Optional<AcademicActivity> findWithDetailsById(Long id);

    @EntityGraph(attributePaths = {"department", "createdBy"})
    List<AcademicActivity> findAllByOrderByActivityDateTimeDesc();

    @Query("""
            SELECT aa FROM AcademicActivity aa
            LEFT JOIN FETCH aa.department d
            JOIN FETCH aa.createdBy cb
            WHERE aa.status = :status
              AND aa.targetAudience IN :audiences
              AND (d IS NULL OR :departmentId IS NULL OR d.id = :departmentId)
              AND (COALESCE(aa.endDateTime, aa.activityDateTime) >= :now)
            ORDER BY aa.activityDateTime ASC
            """)
    List<AcademicActivity> findUpcomingForAudience(@Param("status") ActivityStatus status,
                                                   @Param("audiences") Collection<TargetAudience> audiences,
                                                   @Param("departmentId") Long departmentId,
                                                   @Param("now") LocalDateTime now);

    @Query("""
            SELECT aa FROM AcademicActivity aa
            LEFT JOIN FETCH aa.department d
            JOIN FETCH aa.createdBy cb
            WHERE aa.status = :status
              AND aa.targetAudience IN :audiences
              AND (d IS NULL OR :departmentId IS NULL OR d.id = :departmentId)
            ORDER BY aa.activityDateTime DESC
            """)
    List<AcademicActivity> findVisibleForAudience(@Param("status") ActivityStatus status,
                                                  @Param("audiences") Collection<TargetAudience> audiences,
                                                  @Param("departmentId") Long departmentId);

    @Query("""
            SELECT aa FROM AcademicActivity aa
            LEFT JOIN FETCH aa.department d
            JOIN FETCH aa.createdBy cb
            WHERE aa.status = com.edutime.entity.enums.ActivityStatus.PUBLISHED
              AND COALESCE(aa.endDateTime, aa.activityDateTime) >= :now
            ORDER BY aa.activityDateTime ASC
            """)
    List<AcademicActivity> findUpcomingPublished(@Param("now") LocalDateTime now);
}
