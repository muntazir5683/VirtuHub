package com.virtuhub.controller;

import com.virtuhub.dto.request.LeaveRequestDto;
import com.virtuhub.dto.request.LeaveReviewRequest;
import com.virtuhub.dto.response.LeaveResponse;
import com.virtuhub.service.LeaveService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/leaves")
@RequiredArgsConstructor
public class LeaveController {

    private final LeaveService leaveService;

    /** Developer applies for leave. */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public LeaveResponse apply(@Valid @RequestBody LeaveRequestDto request) {
        return leaveService.apply(request);
    }

    /** Developer: own leave history. */
    @GetMapping("/mine")
    public List<LeaveResponse> myLeaves() {
        return leaveService.myLeaves();
    }

    /** PM: all leave requests from managed developers. */
    @GetMapping("/team")
    public List<LeaveResponse> teamLeaves() {
        return leaveService.teamLeaves();
    }

    /** PM: approve or reject. Approved leave sets developer status to ON_LEAVE. */
    @PatchMapping("/{id}/review")
    public LeaveResponse review(@PathVariable Long id, @Valid @RequestBody LeaveReviewRequest request) {
        return leaveService.review(id, request);
    }
}
