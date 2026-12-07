package com.virtuhub.service;

import com.virtuhub.dto.request.ProjectRequest;
import com.virtuhub.dto.response.ProjectResponse;
import com.virtuhub.exception.ApiException;
import com.virtuhub.model.entity.Project;
import com.virtuhub.model.entity.User;
import com.virtuhub.model.enums.ProjectStatus;
import com.virtuhub.model.enums.Role;
import com.virtuhub.repository.ProjectRepository;
import com.virtuhub.repository.TaskRepository;
import com.virtuhub.repository.UserRepository;
import com.virtuhub.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class ProjectService {

    private final ProjectRepository projectRepository;
    private final UserRepository userRepository;
    private final TaskRepository taskRepository;
    private final SecurityUtils securityUtils;

    @Transactional
    public ProjectResponse create(ProjectRequest request) {
        securityUtils.requireRole(Role.PM);
        User pm = securityUtils.currentUser();

        Project project = Project.builder()
                .name(request.name().trim())
                .description(request.description())
                .startDate(request.startDate())
                .endDate(request.endDate())
                .status(ProjectStatus.IN_PROGRESS)
                .projectManager(pm)
                .developers(resolveDevelopers(request.developerIds(), pm))
                .build();
        return ProjectResponse.from(projectRepository.save(project));
    }

    @Transactional
    public ProjectResponse update(Long id, ProjectRequest request) {
        securityUtils.requireRole(Role.PM);
        Project project = getOwnedProject(id);
        project.setName(request.name().trim());
        project.setDescription(request.description());
        project.setStartDate(request.startDate());
        project.setEndDate(request.endDate());
        if (request.developerIds() != null) {
            project.setDevelopers(resolveDevelopers(request.developerIds(), securityUtils.currentUser()));
        }
        return ProjectResponse.from(project);
    }

    @Transactional(readOnly = true)
    public List<ProjectResponse> listMine() {
        User user = securityUtils.currentUser();
        List<Project> projects = user.getRole() == Role.PM
                ? projectRepository.findByProjectManagerId(user.getId())
                : projectRepository.findByDeveloperId(user.getId());
        return projects.stream().map(ProjectResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public ProjectResponse get(Long id) {
        Project project = projectRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Project not found"));
        ensureAccess(project);
        return ProjectResponse.from(project);
    }

    @Transactional
    public void delete(Long id) {
        securityUtils.requireRole(Role.PM);
        projectRepository.delete(getOwnedProject(id));
    }

    @Transactional
    public ProjectResponse updateStatus(Long id, ProjectStatus status) {
        securityUtils.requireRole(Role.PM);
        if (status == null) {
            throw ApiException.badRequest("Project status is required");
        }
        Project project = getOwnedProject(id);
        project.setStatus(status);
        return ProjectResponse.from(project);
    }

    /** Add one managed developer to an existing project (join table only). */
    @Transactional
    public ProjectResponse assignDeveloper(Long projectId, Long developerId) {
        securityUtils.requireRole(Role.PM);
        User pm = securityUtils.currentUser();
        Project project = getOwnedProject(projectId);
        User developer = requireManagedDeveloper(developerId, pm);

        boolean already = project.getDevelopers().stream().anyMatch(d -> d.getId().equals(developerId));
        if (already) {
            throw ApiException.conflict("Developer is already assigned to this project");
        }
        project.getDevelopers().add(developer);
        return ProjectResponse.from(project);
    }

    /**
     * Remove a developer from a project membership.
     * Does not delete the user account. Project tasks stay; their assignee is cleared if it was this developer.
     */
    @Transactional
    public ProjectResponse unassignDeveloper(Long projectId, Long developerId) {
        securityUtils.requireRole(Role.PM);
        Project project = getOwnedProject(projectId);

        User member = project.getDevelopers().stream()
                .filter(d -> d.getId().equals(developerId))
                .findFirst()
                .orElseThrow(() -> ApiException.notFound("Developer is not assigned to this project"));

        project.getDevelopers().remove(member);
        taskRepository.clearAssigneeOnProject(projectId, developerId);
        return ProjectResponse.from(project);
    }

    public Project getOwnedProject(Long id) {
        User pm = securityUtils.currentUser();
        Project project = projectRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Project not found"));
        if (!project.getProjectManager().getId().equals(pm.getId())) {
            throw ApiException.forbidden("Not your project");
        }
        return project;
    }

    public void ensureAccess(Project project) {
        User user = securityUtils.currentUser();
        if (project.getProjectManager().getId().equals(user.getId())) {
            return;
        }
        boolean member = project.getDevelopers().stream().anyMatch(d -> d.getId().equals(user.getId()));
        if (!member) {
            throw ApiException.forbidden("Not a member of this project");
        }
    }

    private Set<User> resolveDevelopers(List<Long> ids, User pm) {
        Set<User> developers = new HashSet<>();
        if (ids == null) {
            return developers;
        }
        for (Long id : ids) {
            developers.add(requireManagedDeveloper(id, pm));
        }
        return developers;
    }

    private User requireManagedDeveloper(Long developerId, User pm) {
        User d = userRepository.findById(developerId)
                .orElseThrow(() -> ApiException.notFound("Developer not found: " + developerId));
        if (d.getRole() != Role.DEVELOPER
                || d.getCreatedBy() == null
                || !d.getCreatedBy().getId().equals(pm.getId())) {
            throw ApiException.badRequest("Developer " + developerId + " is not managed by you");
        }
        return d;
    }
}