package com.virtuhub.service;

import com.virtuhub.dto.request.DailyWorkRequest;
import com.virtuhub.dto.response.DailyWorkResponse;
import com.virtuhub.exception.ApiException;
import com.virtuhub.model.entity.DailyWork;
import com.virtuhub.model.entity.Project;
import com.virtuhub.model.entity.Task;
import com.virtuhub.model.entity.User;
import com.virtuhub.model.enums.Role;
import com.virtuhub.repository.DailyWorkRepository;
import com.virtuhub.repository.ProjectRepository;
import com.virtuhub.repository.TaskRepository;
import com.virtuhub.repository.UserRepository;
import com.virtuhub.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class DailyWorkService {

    private final DailyWorkRepository dailyWorkRepository;
    private final ProjectRepository projectRepository;
    private final TaskRepository taskRepository;
    private final UserRepository userRepository;
    private final SecurityUtils securityUtils;

    /** Developer logs daily progress ("aaj kitna kaam kiya"). One entry per day (upsert). */
    @Transactional
    public DailyWorkResponse upsert(DailyWorkRequest request) {
        securityUtils.requireRole(Role.DEVELOPER);
        User developer = securityUtils.currentUser();

        DailyWork work = dailyWorkRepository
                .findByDeveloperIdAndWorkDate(developer.getId(), request.workDate())
                .orElse(DailyWork.builder().developer(developer).workDate(request.workDate()).build());

        work.setSummary(request.summary().trim());
        work.setHoursSpent(request.hoursSpent());

        if (request.projectId() != null) {
            Project project = projectRepository.findById(request.projectId())
                    .orElseThrow(() -> ApiException.notFound("Project not found"));
            boolean member = project.getDevelopers().stream()
                    .anyMatch(d -> d.getId().equals(developer.getId()));
            if (!member) {
                throw ApiException.forbidden("Not on this project");
            }
            work.setProject(project);
        } else {
            work.setProject(null);
        }

        if (request.taskId() != null) {
            Task task = taskRepository.findById(request.taskId())
                    .orElseThrow(() -> ApiException.notFound("Task not found"));
            work.setTask(task);
        } else {
            work.setTask(null);
        }

        return DailyWorkResponse.from(dailyWorkRepository.save(work));
    }

    @Transactional(readOnly = true)
    public List<DailyWorkResponse> myWork(LocalDate from, LocalDate to) {
        securityUtils.requireRole(Role.DEVELOPER);
        Long id = securityUtils.currentPrincipal().getId();
        LocalDate start = from != null ? from : LocalDate.now().minusDays(7);
        LocalDate end = to != null ? to : LocalDate.now();
        return dailyWorkRepository.findByDeveloperIdAndWorkDateBetween(id, start, end).stream()
                .map(DailyWorkResponse::from)
                .toList();
    }

    /** PM: today's work across managed developers. */
    @Transactional(readOnly = true)
    public List<DailyWorkResponse> todaysWorkForPm() {
        securityUtils.requireRole(Role.PM);
        Long pmId = securityUtils.currentPrincipal().getId();
        return dailyWorkRepository.findByDeveloper_CreatedBy_IdAndWorkDate(pmId, LocalDate.now()).stream()
                .map(DailyWorkResponse::from)
                .toList();
    }

    /** PM: one developer's work history. */
    @Transactional(readOnly = true)
    public List<DailyWorkResponse> forDeveloper(Long developerId, LocalDate from, LocalDate to) {
        securityUtils.requireRole(Role.PM);
        User pm = securityUtils.currentUser();
        User developer = userRepository.findById(developerId)
                .orElseThrow(() -> ApiException.notFound("Developer not found"));
        if (developer.getRole() != Role.DEVELOPER
                || developer.getCreatedBy() == null
                || !developer.getCreatedBy().getId().equals(pm.getId())) {
            throw ApiException.forbidden("Not your developer");
        }
        LocalDate start = from != null ? from : LocalDate.now().minusDays(30);
        LocalDate end = to != null ? to : LocalDate.now();
        return dailyWorkRepository.findByDeveloperIdAndWorkDateBetween(developerId, start, end).stream()
                .map(DailyWorkResponse::from)
                .toList();
    }
}