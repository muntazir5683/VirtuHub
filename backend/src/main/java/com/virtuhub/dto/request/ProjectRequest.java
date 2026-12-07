package com.virtuhub.dto.request;

import jakarta.validation.constraints.NotBlank;

import java.time.LocalDate;
import java.util.List;

public record ProjectRequest(
        @NotBlank String name,
        String description,
        LocalDate startDate,
        LocalDate endDate,
        List<Long> developerIds
) {
}