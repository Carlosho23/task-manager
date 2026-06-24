package com.taskmanager.task_manager.services;

import com.taskmanager.task_manager.dtos.TaskRecordDto;
import com.taskmanager.task_manager.dtos.TaskReportDto;
import com.taskmanager.task_manager.enums.TaskPriority;
import com.taskmanager.task_manager.enums.TaskStatus;
import com.taskmanager.task_manager.models.TaskHistoryModel;
import com.taskmanager.task_manager.models.TaskModel;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public interface TaskService {

    TaskModel createTask(UUID projectId, TaskRecordDto dto, UUID currentUserId);

    Page<TaskModel> findAll(UUID projectId, TaskStatus status, TaskPriority priority,
                            UUID assigneeId, LocalDateTime dueDateFrom, LocalDateTime dueDateTo,
                            Pageable pageable, UUID currentUserId);

    TaskModel findById(UUID projectId, UUID taskId, UUID currentUserId);

    TaskModel updateTask(UUID projectId, UUID taskId, TaskRecordDto dto, UUID currentUserId);

    void deleteTask(UUID projectId, UUID taskId, UUID currentUserId);

    List<TaskModel> search(UUID projectId, String q, UUID currentUserId);

    TaskReportDto report(UUID projectId, UUID currentUserId);

    List<TaskHistoryModel> history(UUID projectId, UUID taskId, UUID currentUserId);
}
