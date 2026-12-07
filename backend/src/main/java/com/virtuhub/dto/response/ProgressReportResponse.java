package com.virtuhub.dto.response;

import com.virtuhub.model.enums.ReportPeriod;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public record ProgressReportResponse(
        ReportPeriod period,
        LocalDate from,
        LocalDate to,
        String summary,
        long totalTasks,
        long completedTasks,
        long delayedTasks,
        long dailyWorkEntries,
        double totalHoursLogged,
        List<DeveloperProgress> developerProgress,
        Map<String, Long> tasksByStatus
) {
    public record DeveloperProgress(
            Long developerId,
            String developerName,
            long tasksAssigned,
            long tasksDone,
            long workEntries,
            double hoursLogged,
            long openFlags
    ) {
    }
}