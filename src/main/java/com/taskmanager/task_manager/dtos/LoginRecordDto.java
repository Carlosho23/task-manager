package com.taskmanager.task_manager.dtos;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

@Schema(description = "Credenciais para autenticação")
public record LoginRecordDto(
        @NotBlank
        @Schema(description = "Nome de usuário cadastrado", example = "joao.silva")
        String username,

        @NotBlank
        @Schema(description = "Senha do usuário", example = "Senha@123")
        String password
) {
}
