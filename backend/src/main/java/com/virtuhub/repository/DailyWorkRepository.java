package com.virtuhub.repository;

import com.virtuhub.model.entity.DailyWork;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface DailyWorkRepository extends JpaRepository<DailyWork, Long> {
    Optional<DailyWork> findByDeveloperIdAndWorkDate(Long developerId, LocalDate workDate);
    List<DailyWork> findByDeveloperIdAndWorkDateBetween(Long developerId, LocalDate start, LocalDate end);
    List<DailyWork> findByDeveloper_CreatedBy_IdAndWorkDate(Long pmId, LocalDate workDate);
    List<DailyWork> findByWorkDateBetween(LocalDate start, LocalDate end);
}