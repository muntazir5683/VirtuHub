package com.virtuhub.repository;

import com.virtuhub.model.entity.LeaveRequest;
import com.virtuhub.model.enums.LeaveStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface LeaveRequestRepository extends JpaRepository<LeaveRequest, Long> {
    List<LeaveRequest> findByDeveloperIdOrderByCreatedAtDesc(Long developerId);
    List<LeaveRequest> findByDeveloper_CreatedBy_IdOrderByCreatedAtDesc(Long pmId);
    List<LeaveRequest> findByStatusAndDeveloper_CreatedBy_Id(LeaveStatus status, Long pmId);

    @Query("""
            SELECT l FROM LeaveRequest l
            WHERE l.developer.id IN :developerIds
              AND l.status = :status
              AND l.startDate <= :rangeEnd
              AND l.endDate >= :rangeStart
            """)
    List<LeaveRequest> findApprovedOverlapping(
            @Param("developerIds") List<Long> developerIds,
            @Param("status") LeaveStatus status,
            @Param("rangeStart") LocalDate rangeStart,
            @Param("rangeEnd") LocalDate rangeEnd);

    @Query("""
            SELECT CASE WHEN COUNT(l) > 0 THEN TRUE ELSE FALSE END
            FROM LeaveRequest l
            WHERE l.developer.id = :developerId
              AND l.status = :status
              AND l.startDate <= :day
              AND l.endDate >= :day
            """)
    boolean existsApprovedCoveringDay(
            @Param("developerId") Long developerId,
            @Param("status") LeaveStatus status,
            @Param("day") LocalDate day
    );
}
