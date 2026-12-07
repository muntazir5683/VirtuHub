package com.virtuhub.dto.request;

import jakarta.validation.constraints.NotBlank;

public record LeaveQueryRequest(
        @NotBlank String subject,
        @NotBlank String message
) {
}