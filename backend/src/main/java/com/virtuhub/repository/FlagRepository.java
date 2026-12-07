package com.virtuhub.repository;

import com.virtuhub.model.entity.Flag;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface FlagRepository extends JpaRepository<Flag, Long> {
    List<Flag> findByRaisedByIdOrderByCreatedAtDesc(Long pmId);
    List<Flag> findByDeveloperIdOrderByCreatedAtDesc(Long developerId);
    List<Flag> findByResolvedFalseAndDeveloperId(Long developerId);
}
