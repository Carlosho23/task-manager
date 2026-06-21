package com.taskmanager.task_manager.dtos;

import jakarta.validation.constraints.NotBlank;

public record LoginRecordDto(@NotBlank String username,
                             @NotBlank String password) {
}
