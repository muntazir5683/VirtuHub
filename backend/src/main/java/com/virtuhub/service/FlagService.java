package com.virtuhub.service;

import com.virtuhub.dto.request.FlagRequest;
import com.virtuhub.dto.response.FlagResponse;
import com.virtuhub.exception.ApiException;
import com.virtuhub.model.entity.Flag;
import com.virtuhub.model.entity.Project;
import com.virtuhub.model.entity.Task;
import com.virtuhub.model.entity.User;
import com.virtuhub.model.enums.FlagType;
import com.virtuhub.model.enums.NotificationType;
import com.virtuhub.model.enums.Role;
import com.virtuhub.model.enums.TaskStatus;
import com.virtuhub.repository.FlagRepository;
import com.virtuhub.repository.ProjectRepository;
import com.virtuhub.repository.TaskRepository;
import com.virtuhub.repository.UserRepository;
import com.virtuhub.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class FlagService {

    private final FlagRepository flagRepository;
    private final UserRepository userRepository;
    private final TaskRepository taskRepository;
    private final ProjectRepository projectRepository;
    private final SecurityUtils securityUtils;
    private final NotificationService notificationService;

    @Transactional
    public FlagResponse raise(FlagRequest request) {
        securityUtils.requireRole(Role.PM);
        User pm = securityUtils.currentUser();

        if (request.developerId() == null && request.taskId() == null) {
            throw ApiException.badRequest("Flag must target a developer and/or a task");
        }

        User developer = null;
        if (request.developerId() != null) {
            developer = userRepository.findById(request.developerId())
                    .orElseThrow(() -> ApiException.notFound("Developer not found"));
            if (developer.getCreatedBy() == null || !developer.getCreatedBy().getId().equals(pm.getId())) {
                throw ApiException.forbidden("Not your developer");
            }
        }

        Task task = null;
        if (request.taskId() != null) {
            task = taskRepository.findById(request.taskId())
                    .orElseThrow(() -> ApiException.notFound("Task not found"));
            if (!task.getProject().getProjectManager().getId().equals(pm.getId())) {
                throw ApiException.forbidden("Not your task");
            }
            if (request.type() == FlagType.DELAYED) {
                task.setStatus(TaskStatus.DELAYED);
            } else if (request.type() == FlagType.STUCK) {
                task.setStatus(TaskStatus.STUCK);
            }
            if (developer == null && task.getAssignee() != null) {
                developer = task.getAssignee();
            }
        }

        Project project = null;
        if (request.projectId() != null) {
            project = projectRepository.findById(request.projectId())
                    .orElseThrow(() -> ApiException.notFound("Project not found"));
            if (!project.getProjectManager().getId().equals(pm.getId())) {
                throw ApiException.forbidden("Not your project");
            }
        } else if (task != null) {
            project = task.getProject();
        }

        Flag flag = Flag.builder()
                .type(request.type())
                .reason(request.reason().trim())
                .raisedBy(pm)
                .developer(developer)
                .task(task)
                .project(project)
                .build();
        flagRepository.save(flag);

        if (developer != null) {
            String taskPart = task != null ? " (task: " + task.getTitle() + ")" : "";
            notificationService.notify(
                    developer,
                    NotificationType.FLAG,
                    "Flag raised: " + request.type().name(),
                    request.reason().trim() + taskPart,
                    "flag:" + flag.getId()
            );
        }

        return FlagResponse.from(flag);
    }

    @Transactional(readOnly = true)
    public List<FlagResponse> listForPm() {
        securityUtils.requireRole(Role.PM);
        return flagRepository.findByRaisedByIdOrderByCreatedAtDesc(securityUtils.currentPrincipal().getId())
                .stream().map(FlagResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<FlagResponse> myFlags() {
        securityUtils.requireRole(Role.DEVELOPER);
        return flagRepository.findByDeveloperIdOrderByCreatedAtDesc(securityUtils.currentPrincipal().getId())
                .stream().map(FlagResponse::from).toList();
    }

    @Transactional
    public FlagResponse resolve(Long id) {
        securityUtils.requireRole(Role.PM);
        Flag flag = flagRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Flag not found"));
        if (!flag.getRaisedBy().getId().equals(securityUtils.currentPrincipal().getId())) {
            throw ApiException.forbidden("Not your flag");
        }
        flag.setResolved(true);
        return FlagResponse.from(flag);
    }
}