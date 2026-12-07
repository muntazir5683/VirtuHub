package com.virtuhub.controller;

import com.virtuhub.dto.request.LeaveQueryReplyRequest;
import com.virtuhub.dto.request.LeaveQueryRequest;
import com.virtuhub.dto.response.LeaveQueryResponse;
import com.virtuhub.service.LeaveQueryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/leave-queries")
@RequiredArgsConstructor
public class LeaveQueryController {

    private final LeaveQueryService leaveQueryService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public LeaveQueryResponse submit(@Valid @RequestBody LeaveQueryRequest request) {
        return leaveQueryService.submit(request);
    }

    @GetMapping("/mine")
    public List<LeaveQueryResponse> myQueries() {
        return leaveQueryService.myQueries();
    }

    @GetMapping("/pm-status")
    public Map<String, Boolean> pmOnLeave() {
        return Map.of("pmOnLeave", leaveQueryService.isPmOnLeave());
    }

    /** Separate PM section for leave-bot queries (by day optional). */
    @GetMapping("/inbox")
    public List<LeaveQueryResponse> inbox(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date
    ) {
        return leaveQueryService.pmInbox(date);
    }

    @PatchMapping("/{id}/reply")
    public LeaveQueryResponse reply(
            @PathVariable Long id,
            @Valid @RequestBody LeaveQueryReplyRequest request
    ) {
        return leaveQueryService.reply(id, request);
    }
}