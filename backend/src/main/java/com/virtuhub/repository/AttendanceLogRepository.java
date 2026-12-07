package com.virtuhub.repository;

import com.virtuhub.model.entity.AttendanceLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface AttendanceLogRepository extends JpaRepository<AttendanceLog, Long> {

    Optional<AttendanceLog> findByUserIdAndAttendanceDate(Long userId, LocalDate attendanceDate);

    List<AttendanceLog> findByUserIdAndAttendanceDateBetweenOrderByAttendanceDateDesc(
            Long userId, LocalDate from, LocalDate to);

    List<AttendanceLog> findByUser_CreatedBy_IdAndAttendanceDate(Long pmId, LocalDate date);

    List<AttendanceLog> findByUser_CreatedBy_IdAndAttendanceDateBetween(
            Long pmId, LocalDate from, LocalDate to);

    List<AttendanceLog> findByUserIdInAndAttendanceDateBetween(
            List<Long> userIds, LocalDate from, LocalDate to);
}
