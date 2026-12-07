package com.virtuhub.controller;

import com.virtuhub.dto.request.TaskRequest;
import com.virtuhub.dto.response.ProgressSummaryResponse;
import com.virtuhub.dto.response.TaskResponse;
import com.virtuhub.model.enums.TaskStatus;
import com.virtuhub.service.TaskService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/tasks")
@RequiredArgsConstructor
public class TaskController {

    private final TaskService taskService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TaskResponse create(@Valid @RequestBody TaskRequest request) {
        return taskService.create(request);
    }

    @GetMapping
    public List<TaskResponse> myTasks() {
        return taskService.myTasks();
    }

    @GetMapping("/progress")
    public ProgressSummaryResponse progress() {
        return taskService.progressSummary();
    }

    @GetMapping("/project/{projectId}")
    public List<TaskResponse> byProject(@PathVariable Long projectId) {
        return taskService.listForProject(projectId);
    }

    @PutMapping("/{id}")
    public TaskResponse update(@PathVariable Long id, @Valid @RequestBody TaskRequest request) {
        return taskService.update(id, request);
    }

    @PatchMapping("/{id}/status")
    public TaskResponse updateStatus(@PathVariable Long id, @RequestBody Map<String, String> body) {
        return taskService.updateStatus(id, TaskStatus.valueOf(body.get("status")));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        taskService.delete(id);
    }
}