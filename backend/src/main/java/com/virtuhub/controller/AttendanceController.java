package com.virtuhub.controller;

import com.virtuhub.dto.request.AttendanceNotesRequest;
import com.virtuhub.dto.response.AttendanceResponse;
import com.virtuhub.dto.response.MonthlyAttendanceReportResponse;
import com.virtuhub.service.AttendanceService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/attendance")
@RequiredArgsConstructor
public class AttendanceController {

    private final AttendanceService attendanceService;

    @PostMapping("/check-in")
    public AttendanceResponse checkIn(@Valid @RequestBody(required = false) AttendanceNotesRequest request) {
        return attendanceService.checkIn(request != null ? request : new AttendanceNotesRequest(null));
    }

    @PostMapping("/check-out")
    public AttendanceResponse checkOut(@Valid @RequestBody(required = false) AttendanceNotesRequest request) {
        return attendanceService.checkOut(request != null ? request : new AttendanceNotesRequest(null));
    }

    @PostMapping("/break/start")
    public AttendanceResponse startBreak(@Valid @RequestBody(required = false) AttendanceNotesRequest request) {
        return attendanceService.startBreak(request != null ? request : new AttendanceNotesRequest(null));
    }

    @PostMapping("/break/end")
    public AttendanceResponse endBreak(@Valid @RequestBody(required = false) AttendanceNotesRequest request) {
        return attendanceService.endBreak(request != null ? request : new AttendanceNotesRequest(null));
    }

    @GetMapping("/today/me")
    public ResponseEntity<AttendanceResponse> todayMine() {
        AttendanceResponse today = attendanceService.todayMine();
        return today == null ? ResponseEntity.noContent().build() : ResponseEntity.ok(today);
    }

    @GetMapping("/mine")
    public List<AttendanceResponse> mine(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to
    ) {
        return attendanceService.myHistory(from, to);
    }

    @GetMapping("/daily")
    public List<AttendanceResponse> teamDaily(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date
    ) {
        return attendanceService.teamDaily(date);
    }

    @GetMapping("/report")
    public MonthlyAttendanceReportResponse report(
            @RequestParam(required = false) String yearMonth,
            @RequestParam(required = false) Long developerId
    ) {
        return attendanceService.monthlyReport(yearMonth, developerId);
    }

    @GetMapping(value = "/report/csv", produces = "text/csv")
    public ResponseEntity<String> reportCsv(
            @RequestParam(required = false) String yearMonth,
            @RequestParam(required = false) Long developerId
    ) {
        String csv = attendanceService.monthlyReportCsv(yearMonth, developerId);
        String filename = "attendance-" + (yearMonth != null ? yearMonth : "report") + ".csv";
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(new MediaType("text", "csv"))
                .body(csv);
    }
}
