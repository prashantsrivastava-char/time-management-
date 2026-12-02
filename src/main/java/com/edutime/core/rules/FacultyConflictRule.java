package com.edutime.core.rules;

import com.edutime.entity.TimetableEntry;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
public class FacultyConflictRule implements ConflictRule {

    @Override
    public Optional<String> detectConflict(Long candidateFacultyId,
                                           Long candidateClassroomId,
                                           Long candidateCohortId,
                                           TimetableEntry existingEntry) {
        if (existingEntry.getFaculty().getId().equals(candidateFacultyId)) {
            return Optional.of(formatConflict(existingEntry.getFaculty(), existingEntry));
        }
        return Optional.empty();
    }
}
