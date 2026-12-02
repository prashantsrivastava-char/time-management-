package com.edutime.core.rules;

import com.edutime.core.contract.SchedulableResource;
import com.edutime.entity.TimetableEntry;

import java.util.Optional;

/**
 * Strategy interface for polymorphic timetable conflict evaluation.
 */
public interface ConflictRule {

    Optional<String> detectConflict(Long candidateFacultyId,
                                    Long candidateClassroomId,
                                    Long candidateCohortId,
                                    TimetableEntry existingEntry);

    default String formatConflict(SchedulableResource resource, TimetableEntry existingEntry) {
        String slot = existingEntry.getDayOfWeek() + " " + existingEntry.getStartTime()
                + "–" + existingEntry.getEndTime() + " (" + existingEntry.getCourse().getCode() + ")";
        return resource.getResourceType() + " " + resource.getDisplayLabel() + " is already booked on " + slot;
    }
}
