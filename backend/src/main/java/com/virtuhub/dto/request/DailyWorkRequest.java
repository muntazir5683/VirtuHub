package com.virtuhub.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public record DailyWorkRequest(
        @NotNull LocalDate workDate,
        @NotBlank String summary,
        Long projectId,
        Long taskId,
        Double hoursSpent
) {
}