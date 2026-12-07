package com.virtuhub.repository;

import com.virtuhub.model.entity.LeaveQuery;
import com.virtuhub.model.enums.LeaveQueryStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface LeaveQueryRepository extends JpaRepository<LeaveQuery, Long> {
    List<LeaveQuery> findByProjectManagerIdOrderByQueryDateDescCreatedAtDesc(Long pmId);
    List<LeaveQuery> findByProjectManagerIdAndQueryDate(Long pmId, LocalDate queryDate);
    List<LeaveQuery> findByProjectManagerIdAndStatus(Long pmId, LeaveQueryStatus status);
    List<LeaveQuery> findByDeveloperIdOrderByCreatedAtDesc(Long developerId);
}