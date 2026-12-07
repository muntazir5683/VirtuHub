package com.virtuhub.dto.response;

import com.virtuhub.model.entity.Flag;
import com.virtuhub.model.enums.FlagType;

import java.time.Instant;

public record FlagResponse(
        Long id,
        FlagType type,
        String reason,
        Long raisedById,
        String raisedByName,
        Long developerId,
        String developerName,
        Long taskId,
        String taskTitle,
        Long projectId,
        boolean resolved,
        Instant createdAt
) {
    public static FlagResponse from(Flag f) {
        return new FlagResponse(
                f.getId(),
                f.getType(),
                f.getReason(),
                f.getRaisedBy().getId(),
                f.getRaisedBy().getFullName(),
                f.getDeveloper() != null ? f.getDeveloper().getId() : null,
                f.getDeveloper() != null ? f.getDeveloper().getFullName() : null,
                f.getTask() != null ? f.getTask().getId() : null,
                f.getTask() != null ? f.getTask().getTitle() : null,
                f.getProject() != null ? f.getProject().getId() : null,
                f.isResolved(),
                f.getCreatedAt()
        );
    }
}