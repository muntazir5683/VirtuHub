package com.virtuhub.dto.response;

import com.virtuhub.model.entity.Project;
import com.virtuhub.model.enums.ProjectStatus;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public record ProjectResponse(
        Long id,
        String name,
        String description,
        LocalDate startDate,
        LocalDate endDate,
        ProjectStatus status,
        Long projectManagerId,
        String projectManagerName,
        List<UserResponse> developers,
        Instant createdAt
) {
    public static ProjectResponse from(Project p) {
        return new ProjectResponse(
                p.getId(),
                p.getName(),
                p.getDescription(),
                p.getStartDate(),
                p.getEndDate(),
                p.getStatus() != null ? p.getStatus() : ProjectStatus.IN_PROGRESS,
                p.getProjectManager().getId(),
                p.getProjectManager().getFullName(),
                p.getDevelopers().stream().map(UserResponse::from).toList(),
                p.getCreatedAt()
        );
    }
}
