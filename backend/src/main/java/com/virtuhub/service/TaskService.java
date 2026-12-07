package com.virtuhub.service;

import com.virtuhub.dto.request.TaskRequest;
import com.virtuhub.dto.response.ProgressSummaryResponse;
import com.virtuhub.dto.response.ProgressSummaryResponse.ProjectProgress;
import com.virtuhub.dto.response.TaskResponse;
import com.virtuhub.exception.ApiException;
import com.virtuhub.model.entity.Project;
import com.virtuhub.model.entity.Task;
import com.virtuhub.model.entity.User;
import com.virtuhub.model.enums.NotificationType;
import com.virtuhub.model.enums.Role;
import com.virtuhub.model.enums.TaskStatus;
import com.virtuhub.repository.ProjectRepository;
import com.virtuhub.repository.TaskRepository;
import com.virtuhub.repository.UserRepository;
import com.virtuhub.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class TaskService {

    private final TaskRepository taskRepository;
    private final ProjectRepository projectRepository;
    private final UserRepository userRepository;
    private final ProjectService projectService;
    private final SecurityUtils securityUtils;
    private final NotificationService notificationService;

    @Transactional
    public TaskResponse create(TaskRequest request) {
        securityUtils.requireRole(Role.PM);
        User pm = securityUtils.currentUser();
        Project project = projectService.getOwnedProject(request.projectId());

        User assignee = null;
        if (request.assigneeId() != null) {
            assignee = resolveAssignee(request.assigneeId(), project);
        }

        Task task = Task.builder()
                .title(request.title().trim())
                .description(request.description())
                .project(project)
                .assignee(assignee)
                .deadline(request.deadline())
                .status(request.status() != null ? request.status() : TaskStatus.TODO)
                .createdBy(pm)
                .build();
        taskRepository.save(task);
        notifyDeadline(assignee, task);
        return TaskResponse.from(task);
    }

    @Transactional
    public TaskResponse update(Long id, TaskRequest request) {
        Task task = getTaskForPm(id);
        task.setTitle(request.title().trim());
        task.setDescription(request.description());
        task.setDeadline(request.deadline());
        if (request.status() != null) {
            task.setStatus(request.status());
        }
        if (request.assigneeId() != null) {
            task.setAssignee(resolveAssignee(request.assigneeId(), task.getProject()));
        }
        notifyDeadline(task.getAssignee(), task);
        return TaskResponse.from(task);
    }

    @Transactional
    public TaskResponse updateStatus(Long id, TaskStatus status) {
        Task task = taskRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Task not found"));
        User user = securityUtils.currentUser();
        boolean isPm = user.getRole() == Role.PM
                && task.getProject().getProjectManager().getId().equals(user.getId());
        boolean isAssignee = task.getAssignee() != null
                && task.getAssignee().getId().equals(user.getId());
        if (!isPm && !isAssignee) {
            throw ApiException.forbidden("Cannot update this task");
        }
        task.setStatus(status);
        return TaskResponse.from(task);
    }

    @Transactional(readOnly = true)
    public List<TaskResponse> listForProject(Long projectId) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> ApiException.notFound("Project not found"));
        projectService.ensureAccess(project);
        return taskRepository.findByProjectId(projectId).stream().map(TaskResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<TaskResponse> myTasks() {
        User user = securityUtils.currentUser();
        List<Task> tasks = user.getRole() == Role.PM
                ? taskRepository.findByProject_ProjectManager_Id(user.getId())
                : taskRepository.findByAssigneeId(user.getId());
        return tasks.stream().map(TaskResponse::from).toList();
    }

    @Transactional
    public void delete(Long id) {
        taskRepository.delete(getTaskForPm(id));
    }

    @Transactional(readOnly = true)
    public ProgressSummaryResponse progressSummary() {
        securityUtils.requireRole(Role.PM);
        Long pmId = securityUtils.currentPrincipal().getId();
        List<Project> projects = projectRepository.findByProjectManagerId(pmId);
        List<Task> allTasks = taskRepository.findByProject_ProjectManager_Id(pmId);

        long completed = allTasks.stream().filter(t -> t.getStatus() == TaskStatus.DONE).count();
        long overdue = allTasks.stream()
                .filter(t -> t.getStatus() != TaskStatus.DONE && t.getDeadline().isBefore(LocalDate.now()))
                .count();
        long delayedOrStuck = allTasks.stream()
                .filter(t -> t.getStatus() == TaskStatus.DELAYED || t.getStatus() == TaskStatus.STUCK)
                .count();

        List<ProjectProgress> projectProgress = new ArrayList<>();
        for (Project p : projects) {
            List<Task> pt = taskRepository.findByProjectId(p.getId());
            long done = pt.stream().filter(t -> t.getStatus() == TaskStatus.DONE).count();
            long ov = pt.stream()
                    .filter(t -> t.getStatus() != TaskStatus.DONE && t.getDeadline().isBefore(LocalDate.now()))
                    .count();
            projectProgress.add(new ProjectProgress(p.getId(), p.getName(), pt.size(), done, ov));
        }

        return new ProgressSummaryResponse(
                projects.size(),
                allTasks.size(),
                completed,
                overdue,
                delayedOrStuck,
                projectProgress
        );
    }

    private void notifyDeadline(User assignee, Task task) {
        if (assignee == null) {
            return;
        }
        notificationService.notify(
                assignee,
                NotificationType.DEADLINE,
                "Deadline: " + task.getTitle(),
                "Task \"" + task.getTitle() + "\" is due on " + task.getDeadline() + ".",
                "task:" + task.getId()
        );
    }

    private Task getTaskForPm(Long id) {
        securityUtils.requireRole(Role.PM);
        Task task = taskRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Task not found"));
        if (!task.getProject().getProjectManager().getId().equals(securityUtils.currentPrincipal().getId())) {
            throw ApiException.forbidden("Not your task");
        }
        return task;
    }

    private User resolveAssignee(Long assigneeId, Project project) {
        User assignee = userRepository.findById(assigneeId)
                .orElseThrow(() -> ApiException.notFound("Assignee not found"));
        boolean onProject = project.getDevelopers().stream().anyMatch(d -> d.getId().equals(assigneeId));
        if (!onProject) {
            throw ApiException.badRequest("Assignee must be a project developer");
        }
        return assignee;
    }
}