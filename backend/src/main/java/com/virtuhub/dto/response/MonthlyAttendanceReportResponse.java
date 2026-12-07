package com.virtuhub.dto.response;

import java.time.LocalDate;
import java.util.List;

public record MonthlyAttendanceReportResponse(
        String yearMonth,
        LocalDate from,
        LocalDate to,
        List<AttendanceDeveloperSummary> developers
) {
}
