package com.edutime.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class CohortFormDto {
    private Long id;

    @NotBlank(message = "Cohort code is required")
    @Size(max = 30, message = "Cohort code must be at most 30 characters")
    private String code;

    @NotBlank(message = "Cohort name is required")
    @Size(max = 120, message = "Cohort name must be at most 120 characters")
    private String name;

    @NotNull(message = "Department is required")
    private Long departmentId;

    @NotBlank(message = "Academic term is required")
    @Size(max = 60, message = "Academic term must be at most 60 characters")
    private String academicTerm;

    private boolean active = true;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public Long getDepartmentId() { return departmentId; }
    public void setDepartmentId(Long departmentId) { this.departmentId = departmentId; }
    public String getAcademicTerm() { return academicTerm; }
    public void setAcademicTerm(String academicTerm) { this.academicTerm = academicTerm; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}
