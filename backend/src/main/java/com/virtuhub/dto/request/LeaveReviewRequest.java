package com.virtuhub.dto.request;

import com.virtuhub.model.enums.LeaveStatus;
import jakarta.validation.constraints.NotNull;

public record LeaveReviewRequest(
        @NotNull LeaveStatus status,
        String pmResponse
) {
}
