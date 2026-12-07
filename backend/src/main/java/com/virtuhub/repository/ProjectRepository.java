package com.virtuhub.repository;

import com.virtuhub.model.entity.Project;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ProjectRepository extends JpaRepository<Project, Long> {
    List<Project> findByProjectManagerId(Long pmId);

    @Query("SELECT p FROM Project p JOIN p.developers d WHERE d.id = :developerId")
    List<Project> findByDeveloperId(@Param("developerId") Long developerId);
}
