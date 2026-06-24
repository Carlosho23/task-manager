package com.taskmanager.task_manager.exceptions;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.Map;

@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "Resposta de erro padrão da API")
public record ErrorRecordResponse(
        @Schema(description = "Código HTTP do erro", example = "404")
        int code,

        @Schema(description = "Mensagem descritiva do erro", example = "Tarefa não encontrada")
        String message,

        @Schema(description = "Detalhes de validação por campo (presente apenas em erros 400)",
                example = "{\"title\": \"Title is mandatory\"}")
        Map<String, String> errorsDetails
) {
}
