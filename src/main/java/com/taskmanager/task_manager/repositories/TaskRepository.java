package com.taskmanager.task_manager.repositories;

import com.taskmanager.task_manager.enums.TaskStatus;
import com.taskmanager.task_manager.models.TaskModel;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TaskRepository extends JpaRepository<TaskModel, UUID>, JpaSpecificationExecutor<TaskModel> {

    Optional<TaskModel> findByTaskIdAndProjectProjectId(UUID taskId, UUID projectId);

    long countByProjectProjectIdAndAssigneeUserIdAndStatus(UUID projectId, UUID assigneeId, TaskStatus status);

    @Query("SELECT t.status, COUNT(t) FROM TaskModel t WHERE t.project.projectId = :projectId GROUP BY t.status")
    List<Object[]> countByStatusForProject(@Param("projectId") UUID projectId);

    @Query("SELECT t.priority, COUNT(t) FROM TaskModel t WHERE t.project.projectId = :projectId GROUP BY t.priority")
    List<Object[]> countByPriorityForProject(@Param("projectId") UUID projectId);

    @Query("SELECT t FROM TaskModel t WHERE t.project.projectId = :projectId " +
           "AND (LOWER(t.title) LIKE LOWER(CONCAT('%', :q, '%')) " +
           "OR LOWER(t.description) LIKE LOWER(CONCAT('%', :q, '%')))")
    List<TaskModel> searchByText(@Param("projectId") UUID projectId, @Param("q") String q);
}
