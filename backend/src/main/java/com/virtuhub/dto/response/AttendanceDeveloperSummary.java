package com.virtuhub.dto.response;

import java.util.List;

public record AttendanceDeveloperSummary(
        Long developerId,
        String developerName,
        int present,
        int late,
        int halfDay,
        int absent,
        int onLeave,
        double totalHours,
        List<AttendanceDayBreakdown> days
) {
}
