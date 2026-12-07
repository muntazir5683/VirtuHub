package com.virtuhub.dto.request;

import jakarta.validation.constraints.Size;

public record AttendanceNotesRequest(
        @Size(max = 1000) String notes
) {
}
