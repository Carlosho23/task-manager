package com.taskmanager.task_manager.dtos;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "Dados para criação ou atualização de um projeto")
public record ProjectRecordDto(
        @NotBlank(message = "Project name is mandatory")
        @Size(max = 100, message = "Project name must not exceed 100 characters")
        @Schema(description = "Nome do projeto", example = "Sistema de Pagamentos", maxLength = 100)
        String name,

        @Schema(description = "Descrição detalhada do projeto", example = "Modernização do módulo de cobranças")
        String description
) {
}
