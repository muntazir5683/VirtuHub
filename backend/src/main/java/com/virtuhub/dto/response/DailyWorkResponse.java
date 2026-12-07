package com.virtuhub.dto.response;

import com.virtuhub.model.entity.DailyWork;

import java.time.Instant;
import java.time.LocalDate;

public record DailyWorkResponse(
        Long id,
        Long developerId,
        String developerName,
        Long projectId,
        String projectName,
        Long taskId,
        String taskTitle,
        LocalDate workDate,
        String summary,
        Double hoursSpent,
        Instant createdAt
) {
    public static DailyWorkResponse from(DailyWork w) {
        return new DailyWorkResponse(
                w.getId(),
                w.getDeveloper().getId(),
                w.getDeveloper().getFullName(),
                w.getProject() != null ? w.getProject().getId() : null,
                w.getProject() != null ? w.getProject().getName() : null,
                w.getTask() != null ? w.getTask().getId() : null,
                w.getTask() != null ? w.getTask().getTitle() : null,
                w.getWorkDate(),
                w.getSummary(),
                w.getHoursSpent(),
                w.getCreatedAt()
        );
    }
}