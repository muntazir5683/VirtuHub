package com.virtuhub.controller;

import com.virtuhub.dto.request.DailyWorkRequest;
import com.virtuhub.dto.response.DailyWorkResponse;
import com.virtuhub.service.DailyWorkService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/daily-work")
@RequiredArgsConstructor
public class DailyWorkController {

    private final DailyWorkService dailyWorkService;

    @PostMapping
    public DailyWorkResponse upsert(@Valid @RequestBody DailyWorkRequest request) {
        return dailyWorkService.upsert(request);
    }

    @GetMapping("/mine")
    public List<DailyWorkResponse> mine(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to
    ) {
        return dailyWorkService.myWork(from, to);
    }

    @GetMapping("/today")
    public List<DailyWorkResponse> todaysWork() {
        return dailyWorkService.todaysWorkForPm();
    }

    @GetMapping("/developer/{developerId}")
    public List<DailyWorkResponse> forDeveloper(
            @PathVariable Long developerId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to
    ) {
        return dailyWorkService.forDeveloper(developerId, from, to);
    }
}