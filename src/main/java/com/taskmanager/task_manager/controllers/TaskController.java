package com.taskmanager.task_manager.controllers;

import com.taskmanager.task_manager.configs.security.AuthenticationCurrentUserService;
import com.taskmanager.task_manager.dtos.TaskRecordDto;
import com.taskmanager.task_manager.dtos.TaskReportDto;
import com.taskmanager.task_manager.enums.TaskPriority;
import com.taskmanager.task_manager.enums.TaskStatus;
import com.taskmanager.task_manager.exceptions.ErrorRecordResponse;
import com.taskmanager.task_manager.models.TaskHistoryModel;
import com.taskmanager.task_manager.models.TaskModel;
import com.taskmanager.task_manager.services.TaskService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Log4j2
@RestController
@RequiredArgsConstructor
@RequestMapping("/projects/{projectId}/tasks")
@Tag(name = "Tarefas", description = "CRUD de tarefas, busca textual, relatório e histórico de alterações")
public class TaskController {

    final TaskService taskService;
    final AuthenticationCurrentUserService authCurrentUserService;

    @GetMapping
    @Operation(
            summary = "Listar tarefas",
            description = """
                    Retorna tarefas do projeto de forma paginada com filtros opcionais.

                    **Parâmetros de paginação** (via Pageable):
                    - `page` — número da página (0-based)
                    - `size` — itens por página (padrão: 20)
                    - `sort` — campo e direção, ex.: `creationDate,desc`
                    """
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Lista retornada com sucesso"),
            @ApiResponse(responseCode = "401", description = "Não autenticado",
                    content = @Content(schema = @Schema(implementation = ErrorRecordResponse.class))),
            @ApiResponse(responseCode = "403", description = "Sem permissão para acessar este projeto",
                    content = @Content(schema = @Schema(implementation = ErrorRecordResponse.class))),
            @ApiResponse(responseCode = "404", description = "Projeto não encontrado",
                    content = @Content(schema = @Schema(implementation = ErrorRecordResponse.class)))
    })
    public ResponseEntity<Page<TaskModel>> getAllTasks(
            @Parameter(description = "ID do projeto", required = true) @PathVariable UUID projectId,
            @Parameter(description = "Filtrar por status", schema = @Schema(allowableValues = {"TODO", "IN_PROGRESS", "DONE"}))
            @RequestParam(required = false) TaskStatus status,
            @Parameter(description = "Filtrar por prioridade", schema = @Schema(allowableValues = {"LOW", "MEDIUM", "HIGH", "CRITICAL"}))
            @RequestParam(required = false) TaskPriority priority,
            @Parameter(description = "Filtrar por responsável (UUID do usuário)")
            @RequestParam(required = false) UUID assigneeId,
            @Parameter(description = "Prazo a partir de (ISO 8601)", example = "2025-01-01T00:00:00")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime dueDateFrom,
            @Parameter(description = "Prazo até (ISO 8601)", example = "2025-12-31T23:59:59")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime dueDateTo,
            @Parameter(hidden = true) Pageable pageable) {
        UUID currentUserId = authCurrentUserService.getCurrentUser().getUserId();
        return ResponseEntity.ok(taskService.findAll(
                projectId, status, priority, assigneeId, dueDateFrom, dueDateTo, pageable, currentUserId));
    }

    @GetMapping("/search")
    @Operation(
            summary = "Buscar tarefas por texto",
            description = "Busca tarefas cujo título ou descrição contenha o termo informado (case-insensitive)."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Resultados da busca"),
            @ApiResponse(responseCode = "401", description = "Não autenticado",
                    content = @Content(schema = @Schema(implementation = ErrorRecordResponse.class))),
            @ApiResponse(responseCode = "403", description = "Sem permissão para acessar este projeto",
                    content = @Content(schema = @Schema(implementation = ErrorRecordResponse.class))),
            @ApiResponse(responseCode = "404", description = "Projeto não encontrado",
                    content = @Content(schema = @Schema(implementation = ErrorRecordResponse.class)))
    })
    public ResponseEntity<List<TaskModel>> search(
            @Parameter(description = "ID do projeto", required = true) @PathVariable UUID projectId,
            @Parameter(description = "Termo de busca (título ou descrição)", required = true, example = "refatorar")
            @RequestParam String q) {
        UUID currentUserId = authCurrentUserService.getCurrentUser().getUserId();
        return ResponseEntity.ok(taskService.search(projectId, q, currentUserId));
    }

    @GetMapping("/report")
    @Operation(
            summary = "Relatório de tarefas",
            description = "Retorna contadores de tarefas agrupados por status e por prioridade."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Relatório gerado com sucesso"),
            @ApiResponse(responseCode = "401", description = "Não autenticado",
                    content = @Content(schema = @Schema(implementation = ErrorRecordResponse.class))),
            @ApiResponse(responseCode = "403", description = "Sem permissão para acessar este projeto",
                    content = @Content(schema = @Schema(implementation = ErrorRecordResponse.class))),
            @ApiResponse(responseCode = "404", description = "Projeto não encontrado",
                    content = @Content(schema = @Schema(implementation = ErrorRecordResponse.class)))
    })
    public ResponseEntity<TaskReportDto> report(
            @Parameter(description = "ID do projeto", required = true) @PathVariable UUID projectId) {
        UUID currentUserId = authCurrentUserService.getCurrentUser().getUserId();
        return ResponseEntity.ok(taskService.report(projectId, currentUserId));
    }

    @PostMapping
    @Operation(
            summary = "Criar tarefa",
            description = """
                    Cria uma nova tarefa no projeto.

                    **Regras:**
                    - O responsável (`assigneeId`) deve ser membro do projeto
                    - Limite de 5 tarefas `IN_PROGRESS` por responsável (422 se atingido)
                    """
    )
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Tarefa criada com sucesso"),
            @ApiResponse(responseCode = "400", description = "Dados inválidos",
                    content = @Content(schema = @Schema(implementation = ErrorRecordResponse.class))),
            @ApiResponse(responseCode = "401", description = "Não autenticado",
                    content = @Content(schema = @Schema(implementation = ErrorRecordResponse.class))),
            @ApiResponse(responseCode = "403", description = "Sem permissão para acessar este projeto",
                    content = @Content(schema = @Schema(implementation = ErrorRecordResponse.class))),
            @ApiResponse(responseCode = "404", description = "Projeto ou responsável não encontrado",
                    content = @Content(schema = @Schema(implementation = ErrorRecordResponse.class))),
            @ApiResponse(responseCode = "422", description = "Limite de WIP atingido para o responsável",
                    content = @Content(schema = @Schema(implementation = ErrorRecordResponse.class)))
    })
    public ResponseEntity<TaskModel> createTask(
            @Parameter(description = "ID do projeto", required = true) @PathVariable UUID projectId,
            @RequestBody @Valid TaskRecordDto dto) {
        UUID currentUserId = authCurrentUserService.getCurrentUser().getUserId();
        log.debug("POST createTask projectId: {} dto: {}", projectId, dto);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(taskService.createTask(projectId, dto, currentUserId));
    }

    @GetMapping("/{taskId}")
    @Operation(summary = "Buscar tarefa", description = "Retorna os detalhes de uma tarefa específica.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Tarefa encontrada"),
            @ApiResponse(responseCode = "401", description = "Não autenticado",
                    content = @Content(schema = @Schema(implementation = ErrorRecordResponse.class))),
            @ApiResponse(responseCode = "403", description = "Sem permissão para acessar este projeto",
                    content = @Content(schema = @Schema(implementation = ErrorRecordResponse.class))),
            @ApiResponse(responseCode = "404", description = "Tarefa ou projeto não encontrado",
                    content = @Content(schema = @Schema(implementation = ErrorRecordResponse.class)))
    })
    public ResponseEntity<TaskModel> getTask(
            @Parameter(description = "ID do projeto", required = true) @PathVariable UUID projectId,
            @Parameter(description = "ID da tarefa", required = true) @PathVariable UUID taskId) {
        UUID currentUserId = authCurrentUserService.getCurrentUser().getUserId();
        return ResponseEntity.ok(taskService.findById(projectId, taskId, currentUserId));
    }

    @PutMapping("/{taskId}")
    @Operation(
            summary = "Atualizar tarefa",
            description = """
                    Atualiza os campos da tarefa.

                    **Regras de transição de status:**
                    - `DONE → TODO` é **proibido** (422)
                    - Fechar tarefa `CRITICAL` (→ DONE) exige papel **ADMIN** (403)
                    - Limite de 5 tarefas `IN_PROGRESS` por responsável (422)
                    """
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Tarefa atualizada com sucesso"),
            @ApiResponse(responseCode = "400", description = "Dados inválidos",
                    content = @Content(schema = @Schema(implementation = ErrorRecordResponse.class))),
            @ApiResponse(responseCode = "401", description = "Não autenticado",
                    content = @Content(schema = @Schema(implementation = ErrorRecordResponse.class))),
            @ApiResponse(responseCode = "403", description = "Permissão insuficiente para esta operação",
                    content = @Content(schema = @Schema(implementation = ErrorRecordResponse.class))),
            @ApiResponse(responseCode = "404", description = "Tarefa ou projeto não encontrado",
                    content = @Content(schema = @Schema(implementation = ErrorRecordResponse.class))),
            @ApiResponse(responseCode = "422", description = "Transição de status inválida ou limite WIP atingido",
                    content = @Content(schema = @Schema(implementation = ErrorRecordResponse.class)))
    })
    public ResponseEntity<TaskModel> updateTask(
            @Parameter(description = "ID do projeto", required = true) @PathVariable UUID projectId,
            @Parameter(description = "ID da tarefa", required = true) @PathVariable UUID taskId,
            @RequestBody @Valid TaskRecordDto dto) {
        UUID currentUserId = authCurrentUserService.getCurrentUser().getUserId();
        log.debug("PUT updateTask projectId: {} taskId: {}", projectId, taskId);
        return ResponseEntity.ok(taskService.updateTask(projectId, taskId, dto, currentUserId));
    }

    @DeleteMapping("/{taskId}")
    @Operation(summary = "Excluir tarefa", description = "Remove a tarefa permanentemente. Requer papel ADMIN ou ser o criador.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Tarefa excluída com sucesso", content = @Content),
            @ApiResponse(responseCode = "401", description = "Não autenticado",
                    content = @Content(schema = @Schema(implementation = ErrorRecordResponse.class))),
            @ApiResponse(responseCode = "403", description = "Sem permissão para excluir esta tarefa",
                    content = @Content(schema = @Schema(implementation = ErrorRecordResponse.class))),
            @ApiResponse(responseCode = "404", description = "Tarefa ou projeto não encontrado",
                    content = @Content(schema = @Schema(implementation = ErrorRecordResponse.class)))
    })
    public ResponseEntity<Void> deleteTask(
            @Parameter(description = "ID do projeto", required = true) @PathVariable UUID projectId,
            @Parameter(description = "ID da tarefa", required = true) @PathVariable UUID taskId) {
        UUID currentUserId = authCurrentUserService.getCurrentUser().getUserId();
        taskService.deleteTask(projectId, taskId, currentUserId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{taskId}/history")
    @Operation(
            summary = "Histórico de alterações",
            description = "Retorna o audit log da tarefa com todas as mudanças de campo registradas em ordem cronológica."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Histórico retornado com sucesso"),
            @ApiResponse(responseCode = "401", description = "Não autenticado",
                    content = @Content(schema = @Schema(implementation = ErrorRecordResponse.class))),
            @ApiResponse(responseCode = "403", description = "Sem permissão para acessar este projeto",
                    content = @Content(schema = @Schema(implementation = ErrorRecordResponse.class))),
            @ApiResponse(responseCode = "404", description = "Tarefa ou projeto não encontrado",
                    content = @Content(schema = @Schema(implementation = ErrorRecordResponse.class)))
    })
    public ResponseEntity<List<TaskHistoryModel>> history(
            @Parameter(description = "ID do projeto", required = true) @PathVariable UUID projectId,
            @Parameter(description = "ID da tarefa", required = true) @PathVariable UUID taskId) {
        UUID currentUserId = authCurrentUserService.getCurrentUser().getUserId();
        return ResponseEntity.ok(taskService.history(projectId, taskId, currentUserId));
    }
}
