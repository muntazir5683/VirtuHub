package com.virtuhub.service;

import com.virtuhub.dto.request.LeaveQueryReplyRequest;
import com.virtuhub.dto.request.LeaveQueryRequest;
import com.virtuhub.dto.response.LeaveQueryResponse;
import com.virtuhub.exception.ApiException;
import com.virtuhub.model.entity.LeaveQuery;
import com.virtuhub.model.entity.User;
import com.virtuhub.model.enums.AvailabilityStatus;
import com.virtuhub.model.enums.LeaveQueryStatus;
import com.virtuhub.model.enums.Role;
import com.virtuhub.repository.LeaveQueryRepository;
import com.virtuhub.repository.UserRepository;
import com.virtuhub.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/**
 * PM Leave Query Bot — developers submit queries while PM is ON_LEAVE.
 * PM reviews them in a separate inbox when available again.
 */
@Service
@RequiredArgsConstructor
public class LeaveQueryService {

    private final LeaveQueryRepository leaveQueryRepository;
    private final UserRepository userRepository;
    private final SecurityUtils securityUtils;

    @Transactional
    public LeaveQueryResponse submit(LeaveQueryRequest request) {
        securityUtils.requireRole(Role.DEVELOPER);
        User developer = securityUtils.currentUser();
        if (developer.getCreatedBy() == null) {
            throw ApiException.badRequest("No PM associated with your account");
        }

        User pm = userRepository.findById(developer.getCreatedBy().getId())
                .orElseThrow(() -> ApiException.notFound("PM not found"));

        if (pm.getAvailabilityStatus() != AvailabilityStatus.ON_LEAVE) {
            throw ApiException.badRequest(
                    "Leave Query Bot is only available while your PM is On Leave.");
        }

        LeaveQuery query = LeaveQuery.builder()
                .developer(developer)
                .projectManager(pm)
                .queryDate(LocalDate.now())
                .subject(request.subject().trim())
                .message(request.message().trim())
                .status(LeaveQueryStatus.OPEN)
                .build();
        return LeaveQueryResponse.from(leaveQueryRepository.save(query));
    }

    @Transactional(readOnly = true)
    public List<LeaveQueryResponse> myQueries() {
        securityUtils.requireRole(Role.DEVELOPER);
        return leaveQueryRepository
                .findByDeveloperIdOrderByCreatedAtDesc(securityUtils.currentPrincipal().getId())
                .stream().map(LeaveQueryResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<LeaveQueryResponse> pmInbox(LocalDate date) {
        securityUtils.requireRole(Role.PM);
        Long pmId = securityUtils.currentPrincipal().getId();
        List<LeaveQuery> queries = date != null
                ? leaveQueryRepository.findByProjectManagerIdAndQueryDate(pmId, date)
                : leaveQueryRepository.findByProjectManagerIdOrderByQueryDateDescCreatedAtDesc(pmId);
        return queries.stream().map(LeaveQueryResponse::from).toList();
    }

    @Transactional
    public LeaveQueryResponse reply(Long id, LeaveQueryReplyRequest request) {
        securityUtils.requireRole(Role.PM);
        LeaveQuery query = leaveQueryRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Leave query not found"));
        if (!query.getProjectManager().getId().equals(securityUtils.currentPrincipal().getId())) {
            throw ApiException.forbidden("Not your leave query");
        }
        query.setPmReply(request.pmReply().trim());
        query.setStatus(request.status());
        query.setRepliedAt(Instant.now());
        return LeaveQueryResponse.from(query);
    }

    @Transactional(readOnly = true)
    public boolean isPmOnLeave() {
        securityUtils.requireRole(Role.DEVELOPER);
        User developer = securityUtils.currentUser();
        if (developer.getCreatedBy() == null) {
            return false;
        }
        return userRepository.findById(developer.getCreatedBy().getId())
                .map(pm -> pm.getAvailabilityStatus() == AvailabilityStatus.ON_LEAVE)
                .orElse(false);
    }
}