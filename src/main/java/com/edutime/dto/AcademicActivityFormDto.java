package com.edutime.dto;

import com.edutime.entity.enums.ActivityCategory;
import com.edutime.entity.enums.ActivityStatus;
import com.edutime.entity.enums.TargetAudience;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDateTime;

public class AcademicActivityFormDto {

    private Long id;

    @NotBlank(message = "Activity title is required")
    @Size(max = 180, message = "Title must be at most 180 characters")
    private String title;

    @NotBlank(message = "Description is required")
    @Size(max = 1500, message = "Description must be at most 1500 characters")
    private String description;

    @NotNull(message = "Activity date and time is required")
    @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm")
    private LocalDateTime activityDateTime;

    @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm")
    private LocalDateTime endDateTime;

    @NotNull(message = "Category is required")
    private ActivityCategory category;

    @NotNull(message = "Target audience is required")
    private TargetAudience targetAudience;

    @NotNull(message = "Publication status is required")
    private ActivityStatus status = ActivityStatus.PUBLISHED;

    private Long departmentId;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public LocalDateTime getActivityDateTime() { return activityDateTime; }
    public void setActivityDateTime(LocalDateTime activityDateTime) { this.activityDateTime = activityDateTime; }
    public LocalDateTime getEndDateTime() { return endDateTime; }
    public void setEndDateTime(LocalDateTime endDateTime) { this.endDateTime = endDateTime; }
    public ActivityCategory getCategory() { return category; }
    public void setCategory(ActivityCategory category) { this.category = category; }
    public TargetAudience getTargetAudience() { return targetAudience; }
    public void setTargetAudience(TargetAudience targetAudience) { this.targetAudience = targetAudience; }
    public ActivityStatus getStatus() { return status; }
    public void setStatus(ActivityStatus status) { this.status = status; }
    public Long getDepartmentId() { return departmentId; }
    public void setDepartmentId(Long departmentId) { this.departmentId = departmentId; }
}
