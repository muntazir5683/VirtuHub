package com.virtuhub.service;

import com.virtuhub.dto.request.AttendanceNotesRequest;
import com.virtuhub.dto.response.*;
import com.virtuhub.exception.ApiException;
import com.virtuhub.model.entity.AttendanceLog;
import com.virtuhub.model.entity.LeaveRequest;
import com.virtuhub.model.entity.User;
import com.virtuhub.model.enums.AttendanceStatus;
import com.virtuhub.model.enums.AvailabilityStatus;
import com.virtuhub.model.enums.LeaveStatus;
import com.virtuhub.model.enums.Role;
import com.virtuhub.repository.AttendanceLogRepository;
import com.virtuhub.repository.LeaveRequestRepository;
import com.virtuhub.repository.UserRepository;
import com.virtuhub.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.*;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.*;

@Service
@RequiredArgsConstructor
public class AttendanceService {

    /** Check-ins at or after this local time are marked LATE. */
    private static final LocalTime LATE_AFTER = LocalTime.of(10, 0);
    private static final double HALF_DAY_HOURS = 4.0;
    private static final ZoneId ZONE = ZoneId.systemDefault();

    private final AttendanceLogRepository attendanceLogRepository;
    private final LeaveRequestRepository leaveRequestRepository;
    private final UserRepository userRepository;
    private final LeaveService leaveService;
    private final SecurityUtils securityUtils;

    @Transactional
    public AttendanceResponse checkIn(AttendanceNotesRequest request) {
        securityUtils.requireRole(Role.DEVELOPER);
        User user = securityUtils.currentUser();
        leaveService.syncDeveloperLeaveStatus(user);

        if (user.getAvailabilityStatus() == AvailabilityStatus.INACTIVE) {
            throw ApiException.badRequest("Inactive developers cannot check in");
        }

        LocalDate today = LocalDate.now(ZONE);
        if (leaveService.isOnApprovedLeave(user.getId(), today)) {
            throw ApiException.badRequest("You are on approved leave today and cannot check in");
        }

        if (attendanceLogRepository.findByUserIdAndAttendanceDate(user.getId(), today).isPresent()) {
            throw ApiException.conflict("Already checked in today");
        }

        Instant now = Instant.now();
        AttendanceStatus status = !LocalTime.now(ZONE).isBefore(LATE_AFTER)
                ? AttendanceStatus.LATE
                : AttendanceStatus.PRESENT;

        AttendanceLog log = AttendanceLog.builder()
                .user(user)
                .attendanceDate(today)
                .checkInAt(now)
                .totalBreakMinutes(0)
                .status(status)
                .notes(trimNotes(request))
                .build();

        return AttendanceResponse.from(attendanceLogRepository.save(log));
    }

    @Transactional
    public AttendanceResponse checkOut(AttendanceNotesRequest request) {
        AttendanceLog log = requireOpenDayLog();
        Instant now = Instant.now();
        if (!now.isAfter(log.getCheckInAt())) {
            throw ApiException.badRequest("Check-out must be after check-in");
        }

        if (log.getBreakStartedAt() != null) {
            closeOpenBreak(log, now);
        }

        log.setCheckOutAt(now);
        if (request != null && request.notes() != null && !request.notes().isBlank()) {
            log.setNotes(request.notes().trim());
        }

        if (log.getStatus() != AttendanceStatus.ON_LEAVE) {
            double netHours = netWorkedHours(log.getCheckInAt(), now, log.getTotalBreakMinutes());
            if (netHours < HALF_DAY_HOURS) {
                log.setStatus(AttendanceStatus.HALF_DAY);
            }
        }

        return AttendanceResponse.from(attendanceLogRepository.save(log));
    }

    @Transactional
    public AttendanceResponse startBreak(AttendanceNotesRequest request) {
        AttendanceLog log = requireOpenDayLog();
        if (log.getBreakStartedAt() != null) {
            throw ApiException.conflict("Break already in progress");
        }

        Instant now = Instant.now();
        log.setBreakStartedAt(now);
        if (request != null && request.notes() != null && !request.notes().isBlank()) {
            log.setNotes(request.notes().trim());
        }
        return AttendanceResponse.from(attendanceLogRepository.save(log));
    }

    @Transactional
    public AttendanceResponse endBreak(AttendanceNotesRequest request) {
        AttendanceLog log = requireOpenDayLog();
        if (log.getBreakStartedAt() == null) {
            throw ApiException.badRequest("No break in progress");
        }

        Instant now = Instant.now();
        closeOpenBreak(log, now);
        if (request != null && request.notes() != null && !request.notes().isBlank()) {
            log.setNotes(request.notes().trim());
        }
        return AttendanceResponse.from(attendanceLogRepository.save(log));
    }

    @Transactional(readOnly = true)
    public AttendanceResponse todayMine() {
        securityUtils.requireRole(Role.DEVELOPER);
        Long id = securityUtils.currentPrincipal().getId();
        return attendanceLogRepository.findByUserIdAndAttendanceDate(id, LocalDate.now(ZONE))
                .map(AttendanceResponse::from)
                .orElse(null);
    }

    @Transactional(readOnly = true)
    public List<AttendanceResponse> myHistory(LocalDate from, LocalDate to) {
        securityUtils.requireRole(Role.DEVELOPER);
        Long id = securityUtils.currentPrincipal().getId();
        LocalDate start = from != null ? from : LocalDate.now(ZONE).minusDays(30);
        LocalDate end = to != null ? to : LocalDate.now(ZONE);
        return attendanceLogRepository
                .findByUserIdAndAttendanceDateBetweenOrderByAttendanceDateDesc(id, start, end)
                .stream()
                .map(AttendanceResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<AttendanceResponse> teamDaily(LocalDate date) {
        securityUtils.requireRole(Role.PM);
        Long pmId = securityUtils.currentPrincipal().getId();
        LocalDate day = date != null ? date : LocalDate.now(ZONE);
        return attendanceLogRepository.findByUser_CreatedBy_IdAndAttendanceDate(pmId, day).stream()
                .map(AttendanceResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public MonthlyAttendanceReportResponse monthlyReport(String yearMonth, Long developerId) {
        securityUtils.requireRole(Role.PM);
        User pm = securityUtils.currentUser();
        YearMonth ym = parseYearMonth(yearMonth);
        LocalDate from = ym.atDay(1);
        LocalDate to = ym.atEndOfMonth();

        List<User> developers = resolveDevelopers(pm, developerId);
        List<Long> ids = developers.stream().map(User::getId).toList();

        Map<Long, Map<LocalDate, AttendanceLog>> logsByUser = new HashMap<>();
        if (!ids.isEmpty()) {
            attendanceLogRepository.findByUserIdInAndAttendanceDateBetween(ids, from, to)
                    .forEach(log -> logsByUser
                            .computeIfAbsent(log.getUser().getId(), k -> new HashMap<>())
                            .put(log.getAttendanceDate(), log));
        }

        Map<Long, List<LeaveRequest>> leavesByUser = new HashMap<>();
        if (!ids.isEmpty()) {
            leaveRequestRepository.findApprovedOverlapping(ids, LeaveStatus.APPROVED, from, to)
                    .forEach(leave -> leavesByUser
                            .computeIfAbsent(leave.getDeveloper().getId(), k -> new ArrayList<>())
                            .add(leave));
        }

        List<AttendanceDeveloperSummary> summaries = developers.stream()
                .map(dev -> buildSummary(dev, from, to,
                        logsByUser.getOrDefault(dev.getId(), Map.of()),
                        leavesByUser.getOrDefault(dev.getId(), List.of())))
                .toList();

        return new MonthlyAttendanceReportResponse(ym.toString(), from, to, summaries);
    }

    @Transactional(readOnly = true)
    public String monthlyReportCsv(String yearMonth, Long developerId) {
        MonthlyAttendanceReportResponse report = monthlyReport(yearMonth, developerId);
        StringBuilder csv = new StringBuilder();
        csv.append("developerId,developerName,date,status,checkInAt,checkOutAt,hoursWorked,notes,recorded\n");
        DateTimeFormatter instantFmt = DateTimeFormatter.ISO_INSTANT;

        for (AttendanceDeveloperSummary summary : report.developers()) {
            for (AttendanceDayBreakdown day : summary.days()) {
                csv.append(summary.developerId()).append(',')
                        .append(csvEscape(summary.developerName())).append(',')
                        .append(day.date()).append(',')
                        .append(day.status()).append(',')
                        .append(day.checkInAt() != null ? instantFmt.format(day.checkInAt()) : "").append(',')
                        .append(day.checkOutAt() != null ? instantFmt.format(day.checkOutAt()) : "").append(',')
                        .append(day.hoursWorked() != null ? day.hoursWorked() : "").append(',')
                        .append(csvEscape(day.notes())).append(',')
                        .append(day.recorded())
                        .append('\n');
            }
        }

        csv.append('\n').append("SUMMARY\n");
        csv.append("developerId,developerName,present,late,halfDay,absent,onLeave,totalHours\n");
        for (AttendanceDeveloperSummary summary : report.developers()) {
            csv.append(summary.developerId()).append(',')
                    .append(csvEscape(summary.developerName())).append(',')
                    .append(summary.present()).append(',')
                    .append(summary.late()).append(',')
                    .append(summary.halfDay()).append(',')
                    .append(summary.absent()).append(',')
                    .append(summary.onLeave()).append(',')
                    .append(summary.totalHours())
                    .append('\n');
        }
        return csv.toString();
    }

    private AttendanceLog requireOpenDayLog() {
        securityUtils.requireRole(Role.DEVELOPER);
        User user = securityUtils.currentUser();
        LocalDate today = LocalDate.now(ZONE);
        AttendanceLog log = attendanceLogRepository.findByUserIdAndAttendanceDate(user.getId(), today)
                .orElseThrow(() -> ApiException.badRequest("Check in before this action"));
        if (log.getCheckOutAt() != null) {
            throw ApiException.conflict("Already checked out today");
        }
        if (log.getCheckInAt() == null) {
            throw ApiException.badRequest("Missing check-in time");
        }
        return log;
    }

    private static void closeOpenBreak(AttendanceLog log, Instant end) {
        Instant start = log.getBreakStartedAt();
        if (start == null) {
            return;
        }
        if (!end.isAfter(start)) {
            throw ApiException.badRequest("Break end must be after break start");
        }
        long minutes = Duration.between(start, end).toMinutes();
        log.setTotalBreakMinutes(log.getTotalBreakMinutes() + (int) Math.max(0, minutes));
        log.setBreakStartedAt(null);
    }

    private AttendanceDeveloperSummary buildSummary(
            User developer,
            LocalDate from,
            LocalDate to,
            Map<LocalDate, AttendanceLog> logs,
            List<LeaveRequest> leaves
    ) {
        int present = 0, late = 0, halfDay = 0, absent = 0, onLeave = 0;
        double totalHours = 0;
        List<AttendanceDayBreakdown> days = new ArrayList<>();

        for (LocalDate day = from; !day.isAfter(to); day = day.plusDays(1)) {
            AttendanceLog log = logs.get(day);
            boolean weekend = day.getDayOfWeek() == DayOfWeek.SATURDAY || day.getDayOfWeek() == DayOfWeek.SUNDAY;

            if (log != null) {
                int breakMinutes = AttendanceResponse.effectiveBreakMinutes(log);
                Double hours = null;
                if (log.getCheckInAt() != null && log.getCheckOutAt() != null) {
                    hours = netWorkedHours(log.getCheckInAt(), log.getCheckOutAt(), breakMinutes);
                    totalHours += hours;
                }
                switch (log.getStatus()) {
                    case PRESENT -> present++;
                    case LATE -> late++;
                    case HALF_DAY -> halfDay++;
                    case ABSENT -> absent++;
                    case ON_LEAVE -> onLeave++;
                }
                days.add(new AttendanceDayBreakdown(
                        day, log.getStatus(), log.getCheckInAt(), log.getCheckOutAt(),
                        hours, log.getNotes(), true));
                continue;
            }

            if (weekend) {
                continue;
            }

            AttendanceStatus inferred = isOnApprovedLeave(day, leaves)
                    ? AttendanceStatus.ON_LEAVE
                    : AttendanceStatus.ABSENT;
            if (inferred == AttendanceStatus.ON_LEAVE) {
                onLeave++;
            } else {
                absent++;
            }
            days.add(new AttendanceDayBreakdown(day, inferred, null, null, null, null, false));
        }

        totalHours = Math.round(totalHours * 100.0) / 100.0;
        return new AttendanceDeveloperSummary(
                developer.getId(),
                developer.getFullName(),
                present, late, halfDay, absent, onLeave,
                totalHours,
                days
        );
    }

    private List<User> resolveDevelopers(User pm, Long developerId) {
        if (developerId != null) {
            User developer = userRepository.findById(developerId)
                    .orElseThrow(() -> ApiException.notFound("Developer not found"));
            if (developer.getRole() != Role.DEVELOPER
                    || developer.getCreatedBy() == null
                    || !developer.getCreatedBy().getId().equals(pm.getId())) {
                throw ApiException.forbidden("Not your developer");
            }
            return List.of(developer);
        }
        return userRepository.findByCreatedById(pm.getId()).stream()
                .filter(u -> u.getRole() == Role.DEVELOPER)
                .sorted(Comparator.comparing(User::getFullName, String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    private static boolean isOnApprovedLeave(LocalDate day, List<LeaveRequest> leaves) {
        return leaves.stream().anyMatch(l ->
                !day.isBefore(l.getStartDate()) && !day.isAfter(l.getEndDate()));
    }

    private static double netWorkedHours(Instant in, Instant out, int breakMinutes) {
        long grossMinutes = Duration.between(in, out).toMinutes();
        double hours = Math.max(0, grossMinutes - Math.max(0, breakMinutes)) / 60.0;
        return Math.round(hours * 100.0) / 100.0;
    }

    private static YearMonth parseYearMonth(String yearMonth) {
        if (yearMonth == null || yearMonth.isBlank()) {
            return YearMonth.now(ZONE);
        }
        try {
            return YearMonth.parse(yearMonth);
        } catch (DateTimeParseException ex) {
            throw ApiException.badRequest("yearMonth must be YYYY-MM");
        }
    }

    private static String trimNotes(AttendanceNotesRequest request) {
        if (request == null || request.notes() == null || request.notes().isBlank()) {
            return null;
        }
        return request.notes().trim();
    }

    private static String csvEscape(String value) {
        if (value == null) {
            return "";
        }
        String escaped = value.replace("\"", "\"\"");
        if (escaped.contains(",") || escaped.contains("\"") || escaped.contains("\n")) {
            return "\"" + escaped + "\"";
        }
        return escaped;
    }
}
