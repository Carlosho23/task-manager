package com.taskmanager.task_manager.dtos;

import com.taskmanager.task_manager.enums.ProjectRole;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record AddMemberRecordDto(
        @NotNull(message = "User ID is mandatory")
        UUID userId,

        ProjectRole role
) {
}
