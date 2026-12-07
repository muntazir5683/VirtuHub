package com.virtuhub.dto.response;

import com.virtuhub.model.entity.LeaveRequest;
import com.virtuhub.model.enums.LeaveStatus;

import java.time.Instant;
import java.time.LocalDate;

public record LeaveResponse(
        Long id,
        Long developerId,
        String developerName,
        LocalDate startDate,
        LocalDate endDate,
        String reason,
        LeaveStatus status,
        String pmResponse,
        Instant reviewedAt,
        Instant createdAt
) {
    public static LeaveResponse from(LeaveRequest r) {
        return new LeaveResponse(
                r.getId(),
                r.getDeveloper().getId(),
                r.getDeveloper().getFullName(),
                r.getStartDate(),
                r.getEndDate(),
                r.getReason(),
                r.getStatus(),
                r.getPmResponse(),
                r.getReviewedAt(),
                r.getCreatedAt()
        );
    }
}
