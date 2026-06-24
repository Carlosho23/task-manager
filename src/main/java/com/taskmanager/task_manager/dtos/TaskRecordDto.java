package com.taskmanager.task_manager.dtos;

import com.taskmanager.task_manager.enums.TaskPriority;
import com.taskmanager.task_manager.enums.TaskStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;
import java.util.UUID;

@Schema(description = "Dados para criação ou atualização de uma tarefa")
public record TaskRecordDto(
        @NotBlank(message = "Title is mandatory")
        @Size(max = 100, message = "Title must not exceed 100 characters")
        @Schema(description = "Título da tarefa", example = "Implementar autenticação OAuth2", maxLength = 100)
        String title,

        @Schema(description = "Descrição detalhada da tarefa", example = "Integrar com Google e GitHub como providers")
        String description,

        @NotNull(message = "Status is mandatory")
        @Schema(description = "Status atual da tarefa", allowableValues = {"TODO", "IN_PROGRESS", "DONE"}, example = "TODO")
        TaskStatus status,

        @NotNull(message = "Priority is mandatory")
        @Schema(description = "Prioridade da tarefa", allowableValues = {"LOW", "MEDIUM", "HIGH", "CRITICAL"}, example = "HIGH")
        TaskPriority priority,

        @Schema(description = "Prazo de conclusão (ISO 8601)", example = "2025-03-31T18:00:00")
        LocalDateTime dueDate,

        @Schema(description = "ID do usuário responsável pela tarefa (deve ser membro do projeto)", example = "550e8400-e29b-41d4-a716-446655440000")
        UUID assigneeId
) {
}
