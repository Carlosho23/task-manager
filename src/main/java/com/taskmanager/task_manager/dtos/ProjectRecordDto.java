package com.taskmanager.task_manager.dtos;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ProjectRecordDto(
        @NotBlank(message = "Project name is mandatory")
        @Size(max = 100, message = "Project name must not exceed 100 characters")
        String name,

        String description
) {
}
