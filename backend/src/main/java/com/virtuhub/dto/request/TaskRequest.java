package com.virtuhub.dto.request;

import com.virtuhub.model.enums.TaskStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public record TaskRequest(
        @NotBlank String title,
        String description,
        @NotNull Long projectId,
        Long assigneeId,
        @NotNull LocalDate deadline,
        TaskStatus status
) {
}