package com.edutime.entity;

import com.edutime.core.contract.SchedulableResource;
import com.edutime.entity.base.BaseAuditableEntity;
import jakarta.persistence.*;

@Entity
@Table(name = "cohorts",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_cohort_code", columnNames = "code")
        })
public class Cohort extends BaseAuditableEntity implements SchedulableResource {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 30)
    private String code;

    @Column(nullable = false, length = 120)
    private String name;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "department_id", nullable = false, foreignKey = @ForeignKey(name = "fk_cohort_department"))
    private Department department;

    @Column(name = "academic_term", nullable = false, length = 60)
    private String academicTerm;

    @Column(nullable = false)
    private boolean active = true;

    @Override
    public String getSummaryLabel() {
        return code + " (" + name + ")";
    }

    @Override
    public String getResourceType() {
        return "Student cohort";
    }

    @Override
    public String getResourceCode() {
        return code;
    }

    @Override
    public String getDisplayLabel() {
        return code;
    }

    @Override
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public Department getDepartment() { return department; }
    public void setDepartment(Department department) { this.department = department; }
    public String getAcademicTerm() { return academicTerm; }
    public void setAcademicTerm(String academicTerm) { this.academicTerm = academicTerm; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}
