package com.taskmanager.task_manager.services;

import com.taskmanager.task_manager.models.TaskHistoryModel;
import com.taskmanager.task_manager.models.TaskModel;
import com.taskmanager.task_manager.models.UserModel;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public interface TaskHistoryService {

    void recordChanges(TaskModel task, Map<String, String> before, Map<String, String> after, UserModel changedBy);

    List<TaskHistoryModel> findByTaskId(UUID taskId);
}
