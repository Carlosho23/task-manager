package com.taskmanager.task_manager.dtos;

import com.taskmanager.task_manager.enums.ProjectRole;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

@Schema(description = "Dados para adicionar um membro ao projeto")
public record AddMemberRecordDto(
        @NotNull(message = "User ID is mandatory")
        @Schema(description = "ID do usuário a ser adicionado", example = "550e8400-e29b-41d4-a716-446655440000")
        UUID userId,

        @Schema(description = "Papel do membro no projeto (ADMIN ou MEMBER). Padrão: MEMBER",
                allowableValues = {"ADMIN", "MEMBER"}, example = "MEMBER")
        ProjectRole role
) {
}
