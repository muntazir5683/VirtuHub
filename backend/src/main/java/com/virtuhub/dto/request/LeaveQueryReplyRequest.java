package com.virtuhub.dto.request;

import com.virtuhub.model.enums.LeaveQueryStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record LeaveQueryReplyRequest(
        @NotBlank String pmReply,
        @NotNull LeaveQueryStatus status
) {
}