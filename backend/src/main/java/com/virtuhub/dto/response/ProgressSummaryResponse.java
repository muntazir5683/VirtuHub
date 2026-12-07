package com.virtuhub.dto.response;

import java.util.List;

/** Overall task/project progress for the PM. */
public record ProgressSummaryResponse(
        long totalProjects,
        long totalTasks,
        long completedTasks,
        long overdueTasks,
        long delayedOrStuckTasks,
        List<ProjectProgress> projects
) {
    public record ProjectProgress(
            Long projectId,
            String projectName,
            long totalTasks,
            long completedTasks,
            long overdueTasks
    ) {
    }
}