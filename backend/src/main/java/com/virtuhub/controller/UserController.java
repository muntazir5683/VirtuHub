package com.virtuhub.controller;

import com.virtuhub.dto.request.CreateDeveloperRequest;
import com.virtuhub.dto.response.UserResponse;
import com.virtuhub.model.enums.AvailabilityStatus;
import com.virtuhub.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @GetMapping("/me")
    public UserResponse me() {
        return userService.me();
    }

    @PatchMapping("/me/availability")
    public UserResponse updateMyAvailability(@RequestBody Map<String, String> body) {
        AvailabilityStatus status = AvailabilityStatus.valueOf(body.get("status"));
        return userService.updateMyAvailability(status);
    }

    /** PM-only: create a developer account. Developers cannot self-register. */
    @PostMapping("/developers")
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse createDeveloper(@Valid @RequestBody CreateDeveloperRequest request) {
        return userService.createDeveloper(request);
    }

    /** PM-only: list managed developers with Active / Inactive / On Leave status. */
    @GetMapping("/developers")
    public List<UserResponse> listDevelopers() {
        return userService.listMyDevelopers();
    }

    @GetMapping("/{id}")
    public UserResponse get(@PathVariable Long id) {
        return userService.getById(id);
    }

    /** PM-only: set developer status to ACTIVE, INACTIVE, or ON_LEAVE. */
    @PatchMapping("/developers/{id}/status")
    public UserResponse updateStatus(
            @PathVariable Long id,
            @RequestBody Map<String, String> body
    ) {
        AvailabilityStatus status = AvailabilityStatus.valueOf(body.get("status"));
        return userService.updateDeveloperStatus(id, status);
    }

    @PutMapping("/developers/{id}")
    public UserResponse updateDeveloper(
            @PathVariable Long id,
            @RequestBody Map<String, String> body
    ) {
        String fullName = body.get("fullName");
        AvailabilityStatus status = body.containsKey("status") && body.get("status") != null && !body.get("status").isBlank()
                ? AvailabilityStatus.valueOf(body.get("status"))
                : null;
        String specialization = body.containsKey("specialization") ? body.get("specialization") : null;
        return userService.updateDeveloper(id, fullName, status, specialization);
    }
}
