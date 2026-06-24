package com.taskmanager.task_manager.dtos;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.Map;

@Schema(description = "Relatório de tarefas do projeto agrupado por status e por prioridade")
public record TaskReportDto(
        @Schema(description = "Contagem de tarefas por status (TODO, IN_PROGRESS, DONE)",
                example = "{\"TODO\": 5, \"IN_PROGRESS\": 3, \"DONE\": 12}")
        Map<String, Long> byStatus,

        @Schema(description = "Contagem de tarefas por prioridade (LOW, MEDIUM, HIGH, CRITICAL)",
                example = "{\"LOW\": 4, \"MEDIUM\": 8, \"HIGH\": 6, \"CRITICAL\": 2}")
        Map<String, Long> byPriority
) {
}
