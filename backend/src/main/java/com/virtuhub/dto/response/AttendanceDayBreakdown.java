package com.virtuhub.dto.response;

import com.virtuhub.model.enums.AttendanceStatus;

import java.time.Instant;
import java.time.LocalDate;

public record AttendanceDayBreakdown(
        LocalDate date,
        AttendanceStatus status,
        Instant checkInAt,
        Instant checkOutAt,
        Double hoursWorked,
        String notes,
        boolean recorded
) {
}
