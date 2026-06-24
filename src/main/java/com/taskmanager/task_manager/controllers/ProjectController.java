package com.taskmanager.task_manager.controllers;

import com.taskmanager.task_manager.configs.security.AuthenticationCurrentUserService;
import com.taskmanager.task_manager.dtos.AddMemberRecordDto;
import com.taskmanager.task_manager.dtos.ProjectRecordDto;
import com.taskmanager.task_manager.exceptions.ErrorRecordResponse;
import com.taskmanager.task_manager.models.ProjectMemberModel;
import com.taskmanager.task_manager.models.ProjectModel;
import com.taskmanager.task_manager.services.ProjectService;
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
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@Log4j2
@RestController
@RequiredArgsConstructor
@RequestMapping("/projects")
@Tag(name = "Projetos", description = "Gerenciamento de projetos e membros")
public class ProjectController {

    final ProjectService projectService;
    final AuthenticationCurrentUserService authCurrentUserService;

    @GetMapping
    @Operation(
            summary = "Listar projetos",
            description = "Retorna de forma paginada todos os projetos dos quais o usuário autenticado é membro ou dono."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Lista retornada com sucesso"),
            @ApiResponse(responseCode = "401", description = "Não autenticado",
                    content = @Content(schema = @Schema(implementation = ErrorRecordResponse.class)))
    })
    public ResponseEntity<Page<ProjectModel>> getAllProjects(
            @Parameter(hidden = true) Pageable pageable) {
        UUID currentUserId = authCurrentUserService.getCurrentUser().getUserId();
        log.debug("GET getAllProjects userId: {}", currentUserId);
        return ResponseEntity.ok(projectService.findAllByMember(currentUserId, pageable));
    }

    @PostMapping
    @Operation(
            summary = "Criar projeto",
            description = "Cria um novo projeto. O usuário autenticado torna-se dono e ADMIN automaticamente."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Projeto criado com sucesso"),
            @ApiResponse(responseCode = "400", description = "Dados inválidos",
                    content = @Content(schema = @Schema(implementation = ErrorRecordResponse.class))),
            @ApiResponse(responseCode = "401", description = "Não autenticado",
                    content = @Content(schema = @Schema(implementation = ErrorRecordResponse.class)))
    })
    public ResponseEntity<ProjectModel> createProject(@RequestBody @Valid ProjectRecordDto dto) {
        UUID currentUserId = authCurrentUserService.getCurrentUser().getUserId();
        log.debug("POST createProject userId: {} dto: {}", currentUserId, dto);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(projectService.createProject(dto, currentUserId));
    }

    @GetMapping("/{projectId}")
    @Operation(summary = "Buscar projeto", description = "Retorna os detalhes de um projeto. O usuário deve ser membro.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Projeto encontrado"),
            @ApiResponse(responseCode = "401", description = "Não autenticado",
                    content = @Content(schema = @Schema(implementation = ErrorRecordResponse.class))),
            @ApiResponse(responseCode = "403", description = "Sem permissão para acessar este projeto",
                    content = @Content(schema = @Schema(implementation = ErrorRecordResponse.class))),
            @ApiResponse(responseCode = "404", description = "Projeto não encontrado",
                    content = @Content(schema = @Schema(implementation = ErrorRecordResponse.class)))
    })
    public ResponseEntity<ProjectModel> getProject(
            @Parameter(description = "ID do projeto", required = true) @PathVariable UUID projectId) {
        UUID currentUserId = authCurrentUserService.getCurrentUser().getUserId();
        log.debug("GET getProject projectId: {} userId: {}", projectId, currentUserId);
        return ResponseEntity.ok(projectService.findById(projectId, currentUserId));
    }

    @PutMapping("/{projectId}")
    @Operation(summary = "Atualizar projeto", description = "Atualiza nome e descrição do projeto. Requer papel ADMIN.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Projeto atualizado com sucesso"),
            @ApiResponse(responseCode = "400", description = "Dados inválidos",
                    content = @Content(schema = @Schema(implementation = ErrorRecordResponse.class))),
            @ApiResponse(responseCode = "401", description = "Não autenticado",
                    content = @Content(schema = @Schema(implementation = ErrorRecordResponse.class))),
            @ApiResponse(responseCode = "403", description = "Apenas ADMIN pode editar o projeto",
                    content = @Content(schema = @Schema(implementation = ErrorRecordResponse.class))),
            @ApiResponse(responseCode = "404", description = "Projeto não encontrado",
                    content = @Content(schema = @Schema(implementation = ErrorRecordResponse.class)))
    })
    public ResponseEntity<ProjectModel> updateProject(
            @Parameter(description = "ID do projeto", required = true) @PathVariable UUID projectId,
            @RequestBody @Valid ProjectRecordDto dto) {
        UUID currentUserId = authCurrentUserService.getCurrentUser().getUserId();
        log.debug("PUT updateProject projectId: {} userId: {}", projectId, currentUserId);
        return ResponseEntity.ok(projectService.updateProject(projectId, dto, currentUserId));
    }

    @DeleteMapping("/{projectId}")
    @Operation(summary = "Excluir projeto", description = "Remove o projeto permanentemente. Exclusivo do dono do projeto.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Projeto excluído com sucesso", content = @Content),
            @ApiResponse(responseCode = "401", description = "Não autenticado",
                    content = @Content(schema = @Schema(implementation = ErrorRecordResponse.class))),
            @ApiResponse(responseCode = "403", description = "Apenas o dono pode excluir o projeto",
                    content = @Content(schema = @Schema(implementation = ErrorRecordResponse.class))),
            @ApiResponse(responseCode = "404", description = "Projeto não encontrado",
                    content = @Content(schema = @Schema(implementation = ErrorRecordResponse.class)))
    })
    public ResponseEntity<Void> deleteProject(
            @Parameter(description = "ID do projeto", required = true) @PathVariable UUID projectId) {
        UUID currentUserId = authCurrentUserService.getCurrentUser().getUserId();
        log.debug("DELETE deleteProject projectId: {} userId: {}", projectId, currentUserId);
        projectService.deleteProject(projectId, currentUserId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{projectId}/members")
    @Operation(summary = "Listar membros", description = "Retorna todos os membros do projeto com seus papéis.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Lista de membros retornada"),
            @ApiResponse(responseCode = "401", description = "Não autenticado",
                    content = @Content(schema = @Schema(implementation = ErrorRecordResponse.class))),
            @ApiResponse(responseCode = "403", description = "Sem permissão para acessar este projeto",
                    content = @Content(schema = @Schema(implementation = ErrorRecordResponse.class))),
            @ApiResponse(responseCode = "404", description = "Projeto não encontrado",
                    content = @Content(schema = @Schema(implementation = ErrorRecordResponse.class)))
    })
    public ResponseEntity<List<ProjectMemberModel>> getMembers(
            @Parameter(description = "ID do projeto", required = true) @PathVariable UUID projectId) {
        UUID currentUserId = authCurrentUserService.getCurrentUser().getUserId();
        log.debug("GET getMembers projectId: {} userId: {}", projectId, currentUserId);
        return ResponseEntity.ok(projectService.getMembers(projectId, currentUserId));
    }

    @PostMapping("/{projectId}/members")
    @Operation(
            summary = "Adicionar membro",
            description = "Adiciona um usuário ao projeto com o papel especificado. Requer papel ADMIN."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Membro adicionado com sucesso"),
            @ApiResponse(responseCode = "400", description = "Dados inválidos",
                    content = @Content(schema = @Schema(implementation = ErrorRecordResponse.class))),
            @ApiResponse(responseCode = "401", description = "Não autenticado",
                    content = @Content(schema = @Schema(implementation = ErrorRecordResponse.class))),
            @ApiResponse(responseCode = "403", description = "Apenas ADMIN pode adicionar membros",
                    content = @Content(schema = @Schema(implementation = ErrorRecordResponse.class))),
            @ApiResponse(responseCode = "404", description = "Projeto ou usuário não encontrado",
                    content = @Content(schema = @Schema(implementation = ErrorRecordResponse.class))),
            @ApiResponse(responseCode = "409", description = "Usuário já é membro do projeto",
                    content = @Content(schema = @Schema(implementation = ErrorRecordResponse.class)))
    })
    public ResponseEntity<ProjectMemberModel> addMember(
            @Parameter(description = "ID do projeto", required = true) @PathVariable UUID projectId,
            @RequestBody @Valid AddMemberRecordDto dto) {
        UUID currentUserId = authCurrentUserService.getCurrentUser().getUserId();
        log.debug("POST addMember projectId: {} dto: {}", projectId, dto);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(projectService.addMember(projectId, dto, currentUserId));
    }

    @DeleteMapping("/{projectId}/members/{userId}")
    @Operation(
            summary = "Remover membro",
            description = "Remove um usuário do projeto. Requer papel ADMIN. O dono do projeto não pode ser removido."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Membro removido com sucesso", content = @Content),
            @ApiResponse(responseCode = "401", description = "Não autenticado",
                    content = @Content(schema = @Schema(implementation = ErrorRecordResponse.class))),
            @ApiResponse(responseCode = "403", description = "Apenas ADMIN pode remover membros",
                    content = @Content(schema = @Schema(implementation = ErrorRecordResponse.class))),
            @ApiResponse(responseCode = "404", description = "Projeto ou membro não encontrado",
                    content = @Content(schema = @Schema(implementation = ErrorRecordResponse.class)))
    })
    public ResponseEntity<Void> removeMember(
            @Parameter(description = "ID do projeto", required = true) @PathVariable UUID projectId,
            @Parameter(description = "ID do usuário a ser removido", required = true) @PathVariable UUID userId) {
        UUID currentUserId = authCurrentUserService.getCurrentUser().getUserId();
        log.debug("DELETE removeMember projectId: {} userId: {}", projectId, userId);
        projectService.removeMember(projectId, userId, currentUserId);
        return ResponseEntity.noContent().build();
    }
}
