package com.virtuhub.dto.response;

import com.virtuhub.model.entity.LeaveQuery;
import com.virtuhub.model.enums.LeaveQueryStatus;

import java.time.Instant;
import java.time.LocalDate;

public record LeaveQueryResponse(
        Long id,
        Long developerId,
        String developerName,
        Long pmId,
        LocalDate queryDate,
        String subject,
        String message,
        LeaveQueryStatus status,
        String pmReply,
        Instant repliedAt,
        Instant createdAt
) {
    public static LeaveQueryResponse from(LeaveQuery q) {
        return new LeaveQueryResponse(
                q.getId(),
                q.getDeveloper().getId(),
                q.getDeveloper().getFullName(),
                q.getProjectManager().getId(),
                q.getQueryDate(),
                q.getSubject(),
                q.getMessage(),
                q.getStatus(),
                q.getPmReply(),
                q.getRepliedAt(),
                q.getCreatedAt()
        );
    }
}