package com.virtuhub.dto.request;

import com.virtuhub.model.enums.FlagType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record FlagRequest(
        @NotNull FlagType type,
        @NotBlank String reason,
        Long developerId,
        Long taskId,
        Long projectId
) {
}