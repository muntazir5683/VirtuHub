package com.virtuhub.repository;

import com.virtuhub.model.entity.Task;
import com.virtuhub.model.enums.TaskStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface TaskRepository extends JpaRepository<Task, Long> {
    List<Task> findByProjectId(Long projectId);
    List<Task> findByAssigneeId(Long assigneeId);
    List<Task> findByProject_ProjectManager_Id(Long pmId);
    long countByProjectId(Long projectId);
    long countByProjectIdAndStatus(Long projectId, TaskStatus status);
    long countByAssigneeIdAndStatus(Long assigneeId, TaskStatus status);

    /** Keep tasks; clear assignee when a developer is removed from a project. */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            UPDATE Task t SET t.assignee = null
            WHERE t.project.id = :projectId AND t.assignee.id = :developerId
            """)
    int clearAssigneeOnProject(
            @Param("projectId") Long projectId,
            @Param("developerId") Long developerId
    );
}
