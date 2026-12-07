package com.virtuhub.dto.response;

import com.virtuhub.model.entity.Task;
import com.virtuhub.model.enums.TaskStatus;

import java.time.Instant;
import java.time.LocalDate;

public record TaskResponse(
        Long id,
        String title,
        String description,
        TaskStatus status,
        LocalDate deadline,
        Long projectId,
        String projectName,
        Long assigneeId,
        String assigneeName,
        boolean overdue,
        Instant createdAt
) {
    public static TaskResponse from(Task t) {
        boolean overdue = t.getDeadline().isBefore(LocalDate.now())
                && t.getStatus() != TaskStatus.DONE;
        return new TaskResponse(
                t.getId(),
                t.getTitle(),
                t.getDescription(),
                t.getStatus(),
                t.getDeadline(),
                t.getProject().getId(),
                t.getProject().getName(),
                t.getAssignee() != null ? t.getAssignee().getId() : null,
                t.getAssignee() != null ? t.getAssignee().getFullName() : null,
                overdue,
                t.getCreatedAt()
        );
    }
}