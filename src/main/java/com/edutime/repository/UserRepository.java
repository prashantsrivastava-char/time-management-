package com.edutime.repository;

import com.edutime.entity.User;
import com.edutime.entity.enums.Role;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    @EntityGraph(attributePaths = {"department", "cohort"})
    Optional<User> findByEmailIgnoreCase(String email);

    @EntityGraph(attributePaths = {"department", "cohort"})
    Optional<User> findWithDetailsById(Long id);

    boolean existsByEmailIgnoreCase(String email);
    boolean existsByInstitutionalIdIgnoreCase(String institutionalId);
    boolean existsByEmailIgnoreCaseAndIdNot(String email, Long id);
    boolean existsByInstitutionalIdIgnoreCaseAndIdNot(String institutionalId, Long id);

    long countByRoleAndActiveTrue(Role role);
    long countByRole(Role role);
    boolean existsByRole(Role role);

    @EntityGraph(attributePaths = {"department", "cohort"})
    List<User> findByRoleAndActiveTrueOrderByFullNameAsc(Role role);

    @EntityGraph(attributePaths = {"department", "cohort"})
    @Query("""
            SELECT u FROM User u
            WHERE (:keyword IS NULL OR :keyword = ''
                   OR LOWER(u.fullName) LIKE LOWER(CONCAT('%', :keyword, '%'))
                   OR LOWER(u.email) LIKE LOWER(CONCAT('%', :keyword, '%'))
                   OR LOWER(u.institutionalId) LIKE LOWER(CONCAT('%', :keyword, '%')))
              AND (:role IS NULL OR u.role = :role)
              AND (:departmentId IS NULL OR u.department.id = :departmentId)
              AND (:active IS NULL OR u.active = :active)
            """)
    Page<User> searchUsers(@Param("keyword") String keyword,
                           @Param("role") Role role,
                           @Param("departmentId") Long departmentId,
                           @Param("active") Boolean active,
                           Pageable pageable);
}
