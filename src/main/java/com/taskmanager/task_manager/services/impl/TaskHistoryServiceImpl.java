package com.taskmanager.task_manager.services.impl;

import com.taskmanager.task_manager.models.TaskHistoryModel;
import com.taskmanager.task_manager.models.TaskModel;
import com.taskmanager.task_manager.models.UserModel;
import com.taskmanager.task_manager.repositories.TaskHistoryRepository;
import com.taskmanager.task_manager.services.TaskHistoryService;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TaskHistoryServiceImpl implements TaskHistoryService {

    final TaskHistoryRepository taskHistoryRepository;

    @Override
    @Transactional
    public void recordChanges(TaskModel task, Map<String, String> before, Map<String, String> after, UserModel changedBy) {
        LocalDateTime now = LocalDateTime.now(ZoneId.of("UTC"));
        List<TaskHistoryModel> entries = new ArrayList<>();

        before.forEach((field, oldValue) -> {
            String newValue = after.get(field);
            if (!Objects.equals(oldValue, newValue)) {
                var entry = new TaskHistoryModel();
                entry.setTask(task);
                entry.setChangedBy(changedBy);
                entry.setChangedAt(now);
                entry.setFieldName(field);
                entry.setOldValue(oldValue);
                entry.setNewValue(newValue);
                entries.add(entry);
            }
        });

        if (!entries.isEmpty()) {
            taskHistoryRepository.saveAll(entries);
        }
    }

    @Override
    public List<TaskHistoryModel> findByTaskId(UUID taskId) {
        return taskHistoryRepository.findByTaskTaskIdOrderByChangedAtDesc(taskId);
    }
}
