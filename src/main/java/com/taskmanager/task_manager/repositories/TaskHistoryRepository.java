package com.taskmanager.task_manager.repositories;

import com.taskmanager.task_manager.models.TaskHistoryModel;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface TaskHistoryRepository extends JpaRepository<TaskHistoryModel, UUID> {

    List<TaskHistoryModel> findByTaskTaskIdOrderByChangedAtDesc(UUID taskId);
}
