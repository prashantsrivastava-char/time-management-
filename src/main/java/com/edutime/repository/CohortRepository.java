package com.edutime.repository;

import com.edutime.entity.Cohort;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CohortRepository extends JpaRepository<Cohort, Long> {
    Optional<Cohort> findByCodeIgnoreCase(String code);
    boolean existsByCodeIgnoreCase(String code);
    boolean existsByCodeIgnoreCaseAndIdNot(String code, Long id);

    @EntityGraph(attributePaths = {"department"})
    List<Cohort> findAllByOrderByCodeAsc();

    @EntityGraph(attributePaths = {"department"})
    List<Cohort> findByActiveTrueOrderByCodeAsc();
}
