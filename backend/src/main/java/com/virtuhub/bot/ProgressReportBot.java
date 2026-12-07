package com.virtuhub.bot;

import com.virtuhub.dto.response.ProgressReportResponse;
import com.virtuhub.dto.response.ProgressReportResponse.DeveloperProgress;
import com.virtuhub.model.entity.DailyWork;
import com.virtuhub.model.entity.User;
import com.virtuhub.model.enums.ReportPeriod;
import com.virtuhub.model.enums.Role;
import com.virtuhub.model.enums.TaskStatus;
import com.virtuhub.repository.DailyWorkRepository;
import com.virtuhub.repository.FlagRepository;
import com.virtuhub.repository.TaskRepository;
import com.virtuhub.repository.UserRepository;
import com.virtuhub.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** Report chatbot — Daily / Weekly / Monthly progress from database data. */
@Service
@RequiredArgsConstructor
public class ProgressReportBot {

    private final DailyWorkRepository dailyWorkRepository;
    private final TaskRepository taskRepository;
    private final FlagRepository flagRepository;
    private final UserRepository userRepository;
    private final SecurityUtils securityUtils;

    @Transactional(readOnly = true)
    public ProgressReportResponse generate(ReportPeriod period) {
        securityUtils.requireRole(Role.PM);
        Long pmId = securityUtils.currentPrincipal().getId();

        LocalDate to = LocalDate.now();
        LocalDate from = switch (period) {
            case DAILY -> to;
            case WEEKLY -> to.with(DayOfWeek.MONDAY);
            case MONTHLY -> to.withDayOfMonth(1);
        };

        List<User> developers = userRepository.findByCreatedById(pmId);
        List<DailyWork> workEntries = dailyWorkRepository.findByWorkDateBetween(from, to).stream()
                .filter(w -> w.getDeveloper().getCreatedBy() != null
                        && w.getDeveloper().getCreatedBy().getId().equals(pmId))
                .toList();

        var allTasks = taskRepository.findByProject_ProjectManager_Id(pmId);
        long totalTasks = allTasks.size();
        long completed = allTasks.stream().filter(t -> t.getStatus() == TaskStatus.DONE).count();
        long delayed = allTasks.stream()
                .filter(t -> t.getStatus() == TaskStatus.DELAYED
                        || t.getStatus() == TaskStatus.STUCK
                        || (t.getDeadline().isBefore(to) && t.getStatus() != TaskStatus.DONE))
                .count();

        Map<String, Long> byStatus = allTasks.stream()
                .collect(Collectors.groupingBy(t -> t.getStatus().name(), Collectors.counting()));

        double totalHours = workEntries.stream()
                .mapToDouble(w -> w.getHoursSpent() != null ? w.getHoursSpent() : 0)
                .sum();

        List<DeveloperProgress> progress = developers.stream().map(dev -> {
            long assigned = allTasks.stream()
                    .filter(t -> t.getAssignee() != null && t.getAssignee().getId().equals(dev.getId()))
                    .count();
            long done = allTasks.stream()
                    .filter(t -> t.getAssignee() != null && t.getAssignee().getId().equals(dev.getId())
                            && t.getStatus() == TaskStatus.DONE)
                    .count();
            List<DailyWork> mine = workEntries.stream()
                    .filter(w -> w.getDeveloper().getId().equals(dev.getId()))
                    .toList();
            double hours = mine.stream()
                    .mapToDouble(w -> w.getHoursSpent() != null ? w.getHoursSpent() : 0)
                    .sum();
            long openFlags = flagRepository.findByResolvedFalseAndDeveloperId(dev.getId()).size();
            return new DeveloperProgress(
                    dev.getId(),
                    dev.getFullName(),
                    assigned,
                    done,
                    mine.size(),
                    hours,
                    openFlags
            );
        }).toList();

        String summary = String.format(
                "%s report (%s → %s): %d/%d tasks done, %d delayed/stuck/overdue, %d work logs, %.1f hours.",
                period.name(), from, to, completed, totalTasks, delayed, workEntries.size(), totalHours
        );

        return new ProgressReportResponse(
                period, from, to, summary, totalTasks, completed, delayed,
                workEntries.size(), totalHours, progress, byStatus
        );
    }
}