package com.taskmanager.task_manager.services.impl;

import com.taskmanager.task_manager.dtos.TaskRecordDto;
import com.taskmanager.task_manager.dtos.TaskReportDto;
import com.taskmanager.task_manager.enums.ProjectRole;
import com.taskmanager.task_manager.enums.TaskPriority;
import com.taskmanager.task_manager.enums.TaskStatus;
import com.taskmanager.task_manager.exceptions.BusinessException;
import com.taskmanager.task_manager.exceptions.ForbiddenException;
import com.taskmanager.task_manager.exceptions.NotFoundException;
import com.taskmanager.task_manager.models.ProjectMemberKey;
import com.taskmanager.task_manager.models.TaskHistoryModel;
import com.taskmanager.task_manager.models.TaskModel;
import com.taskmanager.task_manager.models.UserModel;
import com.taskmanager.task_manager.repositories.ProjectMemberRepository;
import com.taskmanager.task_manager.repositories.TaskRepository;
import com.taskmanager.task_manager.repositories.TaskSpecification;
import com.taskmanager.task_manager.repositories.UserRepository;
import com.taskmanager.task_manager.services.ProjectService;
import com.taskmanager.task_manager.services.TaskHistoryService;
import com.taskmanager.task_manager.services.TaskService;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TaskServiceImpl implements TaskService {

    // Valor fixo de WIP
    private static final int WIP_LIMIT = 5;

    final TaskRepository taskRepository;
    final ProjectMemberRepository projectMemberRepository;
    final UserRepository userRepository;
    final ProjectService projectService;
    final TaskHistoryService taskHistoryService;

    @Override
    @Transactional
    @CacheEvict(value = {"tasks", "taskReport"}, allEntries = true)
    public TaskModel createTask(UUID projectId, TaskRecordDto dto, UUID currentUserId) {
        // findById já verifica se o usuário é membro do projeto; lança 404 se não for
        var project = projectService.findById(projectId, currentUserId);

        var creator = userRepository.findById(currentUserId)
                .orElseThrow(() -> new NotFoundException("Error: User not found"));

        UserModel assignee = null;
        if (dto.assigneeId() != null) {
            // Responsável precisa ser membro do projeto, não só qualquer usuário do sistema
            validateProjectMember(projectId, dto.assigneeId(), "Assignee is not a member of this project");
            assignee = userRepository.findById(dto.assigneeId())
                    .orElseThrow(() -> new NotFoundException("Error: Assignee not found"));
        }

        // Só valida WIP se a tarefa já nasce IN_PROGRESS com responsável definido
        if (dto.status() == TaskStatus.IN_PROGRESS && assignee != null) {
            validateWipLimit(projectId, dto.assigneeId());
        }

        var task = new TaskModel();
        task.setTitle(dto.title());
        task.setDescription(dto.description());
        task.setStatus(dto.status());
        task.setPriority(dto.priority());
        task.setDueDate(dto.dueDate());
        task.setProject(project);
        task.setAssignee(assignee);
        task.setCreatedBy(creator);
        task.setCreationDate(LocalDateTime.now(ZoneId.of("UTC")));
        task.setLastUpdateDate(LocalDateTime.now(ZoneId.of("UTC")));

        return taskRepository.save(task);
    }

    @Override
    // Cache por combinação de filtros — evita queries repetidas em listagens pesadas
    @Cacheable(value = "tasks", key = "#projectId + '-' + #status + '-' + #priority + '-' + #assigneeId + '-' + #pageable")
    public Page<TaskModel> findAll(UUID projectId, TaskStatus status, TaskPriority priority,
                                   UUID assigneeId, LocalDateTime dueDateFrom, LocalDateTime dueDateTo,
                                   Pageable pageable, UUID currentUserId) {
        projectService.findById(projectId, currentUserId);
        var spec = TaskSpecification.filter(projectId, status, priority, assigneeId, dueDateFrom, dueDateTo);
        return taskRepository.findAll(spec, pageable);
    }

    @Override
    public TaskModel findById(UUID projectId, UUID taskId, UUID currentUserId) {
        // Verifica acesso ao projeto antes de buscar a tarefa
        projectService.findById(projectId, currentUserId);
        return taskRepository.findByTaskIdAndProjectProjectId(taskId, projectId)
                .orElseThrow(() -> new NotFoundException("Error: Task not found"));
    }

    @Override
    @Transactional
    @CacheEvict(value = {"tasks", "taskReport"}, allEntries = true)
    public TaskModel updateTask(UUID projectId, UUID taskId, TaskRecordDto dto, UUID currentUserId) {
        var task = findById(projectId, taskId, currentUserId);

        // Validações de negócio antes de qualquer alteração
        validateStatusTransition(task.getStatus(), dto.status());
        validateCriticalClose(task, dto.status(), projectId, currentUserId);

        if (dto.assigneeId() != null) {
            validateProjectMember(projectId, dto.assigneeId(), "Assignee is not a member of this project");
        }

        UUID newAssigneeId = dto.assigneeId();
        boolean assigneeChanging = !java.util.Objects.equals(
                task.getAssignee() != null ? task.getAssignee().getUserId() : null, newAssigneeId);

        // Só conta no WIP se o responsável mudou ou a tarefa não estava IN_PROGRESS antes;
        // evita rejeitar update sem mudança real de status/responsável
        if (dto.status() == TaskStatus.IN_PROGRESS && newAssigneeId != null) {
            boolean wasAlreadyInProgress = task.getStatus() == TaskStatus.IN_PROGRESS
                    && !assigneeChanging;
            if (!wasAlreadyInProgress) {
                validateWipLimit(projectId, newAssigneeId);
            }
        }

        // Captura estado atual antes de modificar para gerar o diff no histórico
        Map<String, String> before = buildSnapshot(task);

        task.setTitle(dto.title());
        task.setDescription(dto.description());
        task.setStatus(dto.status());
        task.setPriority(dto.priority());
        task.setDueDate(dto.dueDate());

        if (dto.assigneeId() != null) {
            var assignee = userRepository.findById(dto.assigneeId())
                    .orElseThrow(() -> new NotFoundException("Error: Assignee not found"));
            task.setAssignee(assignee);
        } else {
            task.setAssignee(null);
        }
        task.setLastUpdateDate(LocalDateTime.now(ZoneId.of("UTC")));

        taskRepository.save(task);

        // Registra no histórico apenas os campos que realmente mudaram
        var changer = userRepository.findById(currentUserId)
                .orElseThrow(() -> new NotFoundException("Error: User not found"));
        taskHistoryService.recordChanges(task, before, buildSnapshot(task), changer);

        return task;
    }

    @Override
    @Transactional
    @CacheEvict(value = {"tasks", "taskReport"}, allEntries = true)
    public void deleteTask(UUID projectId, UUID taskId, UUID currentUserId) {
        var task = findById(projectId, taskId, currentUserId);
        taskRepository.delete(task);
    }

    @Override
    public List<TaskModel> search(UUID projectId, String q, UUID currentUserId) {
        // Acesso ao projeto validado antes da busca textual
        projectService.findById(projectId, currentUserId);
        return taskRepository.searchByText(projectId, q);
    }

    @Override
    @Cacheable(value = "taskReport", key = "#projectId")
    public TaskReportDto report(UUID projectId, UUID currentUserId) {
        projectService.findById(projectId, currentUserId);

        // LinkedHashMap mantém a ordem de inserção nos mapas do relatório
        Map<String, Long> byStatus = new LinkedHashMap<>();
        taskRepository.countByStatusForProject(projectId)
                .forEach(row -> byStatus.put(row[0].toString(), (Long) row[1]));

        Map<String, Long> byPriority = new LinkedHashMap<>();
        taskRepository.countByPriorityForProject(projectId)
                .forEach(row -> byPriority.put(row[0].toString(), (Long) row[1]));

        return new TaskReportDto(byStatus, byPriority);
    }

    @Override
    public List<TaskHistoryModel> history(UUID projectId, UUID taskId, UUID currentUserId) {
        // findById já garante que a tarefa pertence ao projeto e que o usuário tem acesso
        findById(projectId, taskId, currentUserId);
        return taskHistoryService.findByTaskId(taskId);
    }

    // --- helpers privados ---

    private void validateStatusTransition(TaskStatus from, TaskStatus to) {
        // DONE -> TODO é proibido; DONE -> IN_PROGRESS é permitido para reabrir
        if (from == TaskStatus.DONE && to == TaskStatus.TODO) {
            throw new BusinessException("Error: Transition from DONE to TODO is not allowed");
        }
    }

    private void validateCriticalClose(TaskModel task, TaskStatus newStatus, UUID projectId, UUID currentUserId) {
        // Fechar tarefa CRITICAL exige papel ADMIN — regra de negócio definida no desafio
        if (task.getPriority() == TaskPriority.CRITICAL && newStatus == TaskStatus.DONE
                && task.getStatus() != TaskStatus.DONE) {
            var memberKey = new ProjectMemberKey(projectId, currentUserId);
            var member = projectMemberRepository.findById(memberKey)
                    .orElseThrow(() -> new ForbiddenException("Error: Access denied"));
            if (member.getRole() != ProjectRole.ADMIN) {
                throw new ForbiddenException("Error: Only project ADMIN can close CRITICAL tasks");
            }
        }
    }

    private void validateWipLimit(UUID projectId, UUID assigneeId) {
        long inProgress = taskRepository.countByProjectProjectIdAndAssigneeUserIdAndStatus(
                projectId, assigneeId, TaskStatus.IN_PROGRESS);
        if (inProgress >= WIP_LIMIT) {
            throw new BusinessException(
                    "Error: WIP limit reached — assignee already has " + WIP_LIMIT + " tasks IN_PROGRESS");
        }
    }

    private void validateProjectMember(UUID projectId, UUID userId, String errorMessage) {
        if (!projectMemberRepository.existsById(new ProjectMemberKey(projectId, userId))) {
            throw new BusinessException(errorMessage);
        }
    }

    private Map<String, String> buildSnapshot(TaskModel task) {
        // Snapshot em String para facilitar comparação campo a campo no histórico
        Map<String, String> snapshot = new LinkedHashMap<>();
        snapshot.put("title", task.getTitle());
        snapshot.put("description", task.getDescription());
        snapshot.put("status", task.getStatus() != null ? task.getStatus().name() : null);
        snapshot.put("priority", task.getPriority() != null ? task.getPriority().name() : null);
        snapshot.put("dueDate", task.getDueDate() != null ? task.getDueDate().toString() : null);
        snapshot.put("assigneeId", task.getAssignee() != null ? task.getAssignee().getUserId().toString() : null);
        return snapshot;
    }
}
