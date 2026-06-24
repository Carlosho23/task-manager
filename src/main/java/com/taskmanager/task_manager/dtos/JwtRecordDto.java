package com.taskmanager.task_manager.dtos;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

@Schema(description = "Token JWT retornado após autenticação bem-sucedida")
public record JwtRecordDto(
        @NotBlank
        @Schema(description = "Token JWT para uso no header Authorization", example = "eyJhbGciOiJIUzI1NiJ9...")
        String token,

        @Schema(description = "Tipo do token (sempre Bearer)", example = "Bearer")
        String type
) {
    public JwtRecordDto(@NotBlank String token) {
        this(token, "Bearer");
    }
}
