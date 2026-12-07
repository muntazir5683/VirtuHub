package com.virtuhub.controller;

import com.virtuhub.bot.ProgressReportBot;
import com.virtuhub.dto.response.ProgressReportResponse;
import com.virtuhub.model.enums.ReportPeriod;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/reports")
@RequiredArgsConstructor
public class ReportController {

    private final ProgressReportBot progressReportBot;

    @GetMapping("/{period}")
    public ProgressReportResponse generate(@PathVariable ReportPeriod period) {
        return progressReportBot.generate(period);
    }
}