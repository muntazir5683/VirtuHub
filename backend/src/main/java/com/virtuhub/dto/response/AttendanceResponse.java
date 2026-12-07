package com.virtuhub.dto.response;

import com.virtuhub.model.entity.AttendanceLog;
import com.virtuhub.model.enums.AttendanceStatus;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;

public record AttendanceResponse(
        Long id,
        Long userId,
        String fullName,
        LocalDate attendanceDate,
        Instant checkInAt,
        Instant checkOutAt,
        Instant breakStartedAt,
        boolean onBreak,
        int totalBreakMinutes,
        AttendanceStatus status,
        String notes,
        Double hoursWorked,
        Instant createdAt,
        Instant updatedAt
) {
    public static AttendanceResponse from(AttendanceLog log) {
        int breakMinutes = effectiveBreakMinutes(log);
        Double hours = null;
        if (log.getCheckInAt() != null && log.getCheckOutAt() != null) {
            long grossMinutes = Duration.between(log.getCheckInAt(), log.getCheckOutAt()).toMinutes();
            double netHours = Math.max(0, grossMinutes - breakMinutes) / 60.0;
            hours = Math.round(netHours * 100.0) / 100.0;
        }
        return new AttendanceResponse(
                log.getId(),
                log.getUser().getId(),
                log.getUser().getFullName(),
                log.getAttendanceDate(),
                log.getCheckInAt(),
                log.getCheckOutAt(),
                log.getBreakStartedAt(),
                log.getBreakStartedAt() != null,
                breakMinutes,
                log.getStatus(),
                log.getNotes(),
                hours,
                log.getCreatedAt(),
                log.getUpdatedAt()
        );
    }

    /** Includes an open break's elapsed time so UI/report don't undercount break. */
    public static int effectiveBreakMinutes(AttendanceLog log) {
        int total = Math.max(0, log.getTotalBreakMinutes());
        if (log.getBreakStartedAt() != null) {
            Instant end = log.getCheckOutAt() != null ? log.getCheckOutAt() : Instant.now();
            long open = Duration.between(log.getBreakStartedAt(), end).toMinutes();
            if (open > 0) {
                total += (int) open;
            }
        }
        return total;
    }
}
