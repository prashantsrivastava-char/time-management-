package com.edutime.service;

import com.edutime.dto.AcademicActivityFormDto;
import com.edutime.entity.AcademicActivity;
import com.edutime.entity.Department;
import com.edutime.entity.User;
import com.edutime.entity.enums.ActivityStatus;
import com.edutime.entity.enums.Role;
import com.edutime.entity.enums.TargetAudience;
import com.edutime.exception.BusinessValidationException;
import com.edutime.exception.ResourceNotFoundException;
import com.edutime.repository.AcademicActivityRepository;
import com.edutime.repository.DepartmentRepository;
import com.edutime.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class AcademicActivityService {

    private final AcademicActivityRepository activityRepository;
    private final DepartmentRepository departmentRepository;
    private final UserRepository userRepository;
    private final AuditLogService auditLogService;

    public AcademicActivityService(AcademicActivityRepository activityRepository,
                                   DepartmentRepository departmentRepository,
                                   UserRepository userRepository,
                                   AuditLogService auditLogService) {
        this.activityRepository = activityRepository;
        this.departmentRepository = departmentRepository;
        this.userRepository = userRepository;
        this.auditLogService = auditLogService;
    }

    @Transactional(readOnly = true)
    public List<AcademicActivity> getAllForAdmin() {
        return activityRepository.findAllByOrderByActivityDateTimeDesc();
    }

    @Transactional(readOnly = true)
    public List<AcademicActivity> getUpcomingPublishedForAdmin() {
        return activityRepository.findUpcomingPublished(LocalDateTime.now());
    }

    @Transactional(readOnly = true)
    public List<AcademicActivity> getUpcomingForRole(Role role, Long departmentId) {
        return activityRepository.findUpcomingForAudience(
                ActivityStatus.PUBLISHED,
                audiencesForRole(role),
                departmentId,
                LocalDateTime.now()
        );
    }

    @Transactional(readOnly = true)
    public List<AcademicActivity> getVisibleForRole(Role role, Long departmentId) {
        if (role == Role.ADMIN) {
            return activityRepository.findAllByOrderByActivityDateTimeDesc();
        }
        return activityRepository.findVisibleForAudience(
                ActivityStatus.PUBLISHED,
                audiencesForRole(role),
                departmentId
        );
    }

    @Transactional(readOnly = true)
    public AcademicActivity getById(Long id) {
        return activityRepository.findWithDetailsById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Academic activity not found."));
    }

    @Transactional
    public AcademicActivity saveActivity(AcademicActivityFormDto dto, Long creatorId, String actorEmail, String actorRole) {
        if (dto.getEndDateTime() != null && dto.getEndDateTime().isBefore(dto.getActivityDateTime())) {
            throw new BusinessValidationException("Activity end date/time cannot be earlier than the start date/time.");
        }

        User creator = userRepository.findById(creatorId)
                .orElseThrow(() -> new ResourceNotFoundException("Creator user not found."));

        Department department = null;
        if (dto.getDepartmentId() != null) {
            department = departmentRepository.findById(dto.getDepartmentId())
                    .orElseThrow(() -> new BusinessValidationException("Selected department does not exist."));
        }

        boolean isNew = dto.getId() == null;
        AcademicActivity activity = isNew
                ? new AcademicActivity()
                : activityRepository.findById(dto.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Academic activity not found."));

        activity.setTitle(dto.getTitle().trim());
        activity.setDescription(dto.getDescription().trim());
        activity.setActivityDateTime(dto.getActivityDateTime());
        activity.setEndDateTime(dto.getEndDateTime());
        activity.setCategory(dto.getCategory());
        activity.setTargetAudience(dto.getTargetAudience());
        activity.setStatus(dto.getStatus());
        activity.setDepartment(department);
        if (isNew) {
            activity.setCreatedBy(creator);
        }

        AcademicActivity saved = activityRepository.save(activity);
        auditLogService.record(actorEmail, actorRole, isNew ? "CREATE_ACTIVITY" : "UPDATE_ACTIVITY",
                "AcademicActivity", saved.getId(), saved.getTitle() + " [" + saved.getStatus() + "]");
        return saved;
    }

    @Transactional
    public void archiveActivity(Long id, String actorEmail, String actorRole) {
        AcademicActivity activity = activityRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Academic activity not found."));
        activity.setStatus(ActivityStatus.ARCHIVED);
        activityRepository.save(activity);
        auditLogService.record(actorEmail, actorRole, "ARCHIVE_ACTIVITY", "AcademicActivity", activity.getId(),
                "Archived activity: " + activity.getTitle());
    }

    public AcademicActivityFormDto toFormDto(AcademicActivity activity) {
        AcademicActivityFormDto dto = new AcademicActivityFormDto();
        dto.setId(activity.getId());
        dto.setTitle(activity.getTitle());
        dto.setDescription(activity.getDescription());
        dto.setActivityDateTime(activity.getActivityDateTime());
        dto.setEndDateTime(activity.getEndDateTime());
        dto.setCategory(activity.getCategory());
        dto.setTargetAudience(activity.getTargetAudience());
        dto.setStatus(activity.getStatus());
        dto.setDepartmentId(activity.getDepartment() != null ? activity.getDepartment().getId() : null);
        return dto;
    }

    private List<TargetAudience> audiencesForRole(Role role) {
        return switch (role) {
            case FACULTY -> List.of(TargetAudience.ALL, TargetAudience.FACULTY);
            case STUDENT -> List.of(TargetAudience.ALL, TargetAudience.STUDENTS);
            case ADMIN -> List.of(TargetAudience.ALL, TargetAudience.FACULTY, TargetAudience.STUDENTS);
        };
    }
}
