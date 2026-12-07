package com.virtuhub.controller;

import com.virtuhub.dto.request.ProjectRequest;
import com.virtuhub.dto.response.ProjectResponse;
import com.virtuhub.model.enums.ProjectStatus;
import com.virtuhub.service.ProjectService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/projects")
@RequiredArgsConstructor
public class ProjectController {

    private final ProjectService projectService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ProjectResponse create(@Valid @RequestBody ProjectRequest request) {
        return projectService.create(request);
    }

    @GetMapping
    public List<ProjectResponse> list() {
        return projectService.listMine();
    }

    @GetMapping("/{id}")
    public ProjectResponse get(@PathVariable Long id) {
        return projectService.get(id);
    }

    @PutMapping("/{id}")
    public ProjectResponse update(@PathVariable Long id, @Valid @RequestBody ProjectRequest request) {
        return projectService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        projectService.delete(id);
    }

    @PatchMapping("/{id}/status")
    public ProjectResponse updateStatus(@PathVariable Long id, @RequestBody Map<String, String> body) {
        ProjectStatus status = ProjectStatus.valueOf(body.get("status"));
        return projectService.updateStatus(id, status);
    }

    @PostMapping("/{id}/developers/{developerId}")
    public ProjectResponse assignDeveloper(@PathVariable Long id, @PathVariable Long developerId) {
        return projectService.assignDeveloper(id, developerId);
    }

    @DeleteMapping("/{id}/developers/{developerId}")
    public ProjectResponse unassignDeveloper(@PathVariable Long id, @PathVariable Long developerId) {
        return projectService.unassignDeveloper(id, developerId);
    }
}