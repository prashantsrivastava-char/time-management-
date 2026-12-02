package com.edutime.core.rules;

import com.edutime.entity.TimetableEntry;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
public class ClassroomConflictRule implements ConflictRule {

    @Override
    public Optional<String> detectConflict(Long candidateFacultyId,
                                           Long candidateClassroomId,
                                           Long candidateCohortId,
                                           TimetableEntry existingEntry) {
        if (existingEntry.getClassroom().getId().equals(candidateClassroomId)) {
            return Optional.of(formatConflict(existingEntry.getClassroom(), existingEntry));
        }
        return Optional.empty();
    }
}
