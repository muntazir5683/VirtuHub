package com.virtuhub.service;

import com.virtuhub.dto.request.LeaveRequestDto;
import com.virtuhub.dto.request.LeaveReviewRequest;
import com.virtuhub.dto.response.LeaveResponse;
import com.virtuhub.exception.ApiException;
import com.virtuhub.model.entity.LeaveRequest;
import com.virtuhub.model.entity.User;
import com.virtuhub.model.enums.AvailabilityStatus;
import com.virtuhub.model.enums.LeaveStatus;
import com.virtuhub.model.enums.Role;
import com.virtuhub.repository.LeaveRequestRepository;
import com.virtuhub.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

@Service
@RequiredArgsConstructor
public class LeaveService {

    private static final ZoneId ZONE = ZoneId.systemDefault();

    private final LeaveRequestRepository leaveRequestRepository;
    private final SecurityUtils securityUtils;

    /** Developer applies for leave to the PM. */
    @Transactional
    public LeaveResponse apply(LeaveRequestDto request) {
        securityUtils.requireRole(Role.DEVELOPER);
        User developer = securityUtils.currentUser();

        if (request.endDate().isBefore(request.startDate())) {
            throw ApiException.badRequest("End date must be on or after start date");
        }

        LeaveRequest leave = LeaveRequest.builder()
                .developer(developer)
                .startDate(request.startDate())
                .endDate(request.endDate())
                .reason(request.reason().trim())
                .status(LeaveStatus.PENDING)
                .build();

        return LeaveResponse.from(leaveRequestRepository.save(leave));
    }

    /**
     * PM approves or rejects a leave request.
     * ON_LEAVE is applied only when today falls within the approved leave window.
     */
    @Transactional
    public LeaveResponse review(Long id, LeaveReviewRequest request) {
        securityUtils.requireRole(Role.PM);
        User pm = securityUtils.currentUser();
        LeaveRequest leave = leaveRequestRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Leave request not found"));

        User developer = leave.getDeveloper();
        if (developer.getCreatedBy() == null || !developer.getCreatedBy().getId().equals(pm.getId())) {
            throw ApiException.forbidden("Not your developer's leave request");
        }
        if (leave.getStatus() != LeaveStatus.PENDING) {
            throw ApiException.badRequest("Leave request already reviewed");
        }
        if (request.status() != LeaveStatus.APPROVED && request.status() != LeaveStatus.REJECTED) {
            throw ApiException.badRequest("Status must be APPROVED or REJECTED");
        }

        leave.setStatus(request.status());
        leave.setPmResponse(request.pmResponse());
        leave.setReviewedBy(pm);
        leave.setReviewedAt(Instant.now());

        if (request.status() == LeaveStatus.APPROVED || request.status() == LeaveStatus.REJECTED) {
            syncDeveloperLeaveStatus(developer);
        }

        return LeaveResponse.from(leave);
    }

    /**
     * Developers show On Leave only when today is inside an approved leave range.
     * Does not change INACTIVE. PMs keep manually managed ON_LEAVE for the leave-query bot.
     */
    @Transactional
    public void syncDeveloperLeaveStatus(User user) {
        if (user == null || user.getRole() != Role.DEVELOPER) {
            return;
        }
        if (user.getAvailabilityStatus() == AvailabilityStatus.INACTIVE) {
            return;
        }
        LocalDate today = LocalDate.now(ZONE);
        boolean onLeaveToday = isOnApprovedLeave(user.getId(), today);
        if (onLeaveToday) {
            user.setAvailabilityStatus(AvailabilityStatus.ON_LEAVE);
        } else if (user.getAvailabilityStatus() == AvailabilityStatus.ON_LEAVE) {
            user.setAvailabilityStatus(AvailabilityStatus.ACTIVE);
        }
    }

    @Transactional(readOnly = true)
    public boolean isOnApprovedLeave(Long developerId, LocalDate day) {
        return leaveRequestRepository.existsApprovedCoveringDay(developerId, LeaveStatus.APPROVED, day);
    }

    @Transactional(readOnly = true)
    public List<LeaveResponse> myLeaves() {
        securityUtils.requireRole(Role.DEVELOPER);
        return leaveRequestRepository
                .findByDeveloperIdOrderByCreatedAtDesc(securityUtils.currentPrincipal().getId())
                .stream().map(LeaveResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<LeaveResponse> teamLeaves() {
        securityUtils.requireRole(Role.PM);
        return leaveRequestRepository
                .findByDeveloper_CreatedBy_IdOrderByCreatedAtDesc(securityUtils.currentPrincipal().getId())
                .stream().map(LeaveResponse::from).toList();
    }
}
