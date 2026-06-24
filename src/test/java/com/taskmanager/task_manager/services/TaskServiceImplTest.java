package com.taskmanager.task_manager.services;

import com.taskmanager.task_manager.dtos.TaskRecordDto;
import com.taskmanager.task_manager.enums.ProjectRole;
import com.taskmanager.task_manager.enums.TaskPriority;
import com.taskmanager.task_manager.enums.TaskStatus;
import com.taskmanager.task_manager.exceptions.BusinessException;
import com.taskmanager.task_manager.exceptions.ForbiddenException;
import com.taskmanager.task_manager.models.ProjectMemberKey;
import com.taskmanager.task_manager.models.ProjectMemberModel;
import com.taskmanager.task_manager.models.ProjectModel;
import com.taskmanager.task_manager.models.TaskModel;
import com.taskmanager.task_manager.models.UserModel;
import com.taskmanager.task_manager.repositories.ProjectMemberRepository;
import com.taskmanager.task_manager.repositories.TaskRepository;
import com.taskmanager.task_manager.repositories.UserRepository;
import com.taskmanager.task_manager.services.impl.TaskServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TaskServiceImplTest {

    @Mock TaskRepository taskRepository;
    @Mock ProjectMemberRepository projectMemberRepository;
    @Mock UserRepository userRepository;
    @Mock ProjectService projectService;
    @Mock TaskHistoryService taskHistoryService;

    @InjectMocks
    TaskServiceImpl taskService;

    UUID projectId;
    UUID taskId;
    UUID ownerId;
    UUID memberId;

    ProjectModel project;
    UserModel owner;
    UserModel member;
    ProjectMemberModel ownerMembership;
    ProjectMemberModel memberMembership;

    @BeforeEach
    void setUp() {
        projectId = UUID.randomUUID();
        taskId    = UUID.randomUUID();
        ownerId   = UUID.randomUUID();
        memberId  = UUID.randomUUID();

        owner  = new UserModel(); owner.setUserId(ownerId);
        member = new UserModel(); member.setUserId(memberId);

        project = new ProjectModel();
        project.setProjectId(projectId);
        project.setOwner(owner);

        ownerMembership = new ProjectMemberModel();
        ownerMembership.setId(new ProjectMemberKey(projectId, ownerId));
        ownerMembership.setRole(ProjectRole.ADMIN);

        memberMembership = new ProjectMemberModel();
        memberMembership.setId(new ProjectMemberKey(projectId, memberId));
        memberMembership.setRole(ProjectRole.MEMBER);
    }

    // -------------------------------------------------------------------------
    // Status transition: DONE → TODO forbidden
    // -------------------------------------------------------------------------

    @Test
    void updateTask_shouldRejectDoneToTodoTransition() {
        var task = buildTask(TaskStatus.DONE, TaskPriority.LOW);
        var dto  = buildDto(TaskStatus.TODO, TaskPriority.LOW, null);

        when(projectService.findById(projectId, ownerId)).thenReturn(project);
        when(taskRepository.findByTaskIdAndProjectProjectId(taskId, projectId)).thenReturn(Optional.of(task));

        assertThatThrownBy(() -> taskService.updateTask(projectId, taskId, dto, ownerId))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("DONE to TODO");
    }

    @Test
    void updateTask_shouldAllowDoneToInProgressTransition() {
        var task = buildTask(TaskStatus.DONE, TaskPriority.LOW);
        var dto  = buildDto(TaskStatus.IN_PROGRESS, TaskPriority.LOW, null);

        when(projectService.findById(projectId, ownerId)).thenReturn(project);
        when(taskRepository.findByTaskIdAndProjectProjectId(taskId, projectId)).thenReturn(Optional.of(task));
        when(taskRepository.save(any())).thenAnswer(i -> i.getArgument(0));
        when(userRepository.findById(ownerId)).thenReturn(Optional.of(owner));
        doNothing().when(taskHistoryService).recordChanges(any(), any(), any(), any());

        taskService.updateTask(projectId, taskId, dto, ownerId);

        verify(taskRepository).save(task);
    }

    // -------------------------------------------------------------------------
    // CRITICAL task: only ADMIN can close
    // -------------------------------------------------------------------------

    @Test
    void updateTask_shouldRejectCriticalCloseByMember() {
        var task = buildTask(TaskStatus.IN_PROGRESS, TaskPriority.CRITICAL);
        var dto  = buildDto(TaskStatus.DONE, TaskPriority.CRITICAL, null);

        when(projectService.findById(projectId, memberId)).thenReturn(project);
        when(taskRepository.findByTaskIdAndProjectProjectId(taskId, projectId)).thenReturn(Optional.of(task));
        when(projectMemberRepository.findById(new ProjectMemberKey(projectId, memberId)))
                .thenReturn(Optional.of(memberMembership));

        assertThatThrownBy(() -> taskService.updateTask(projectId, taskId, dto, memberId))
                .isInstanceOf(ForbiddenException.class)
                .hasMessageContaining("ADMIN");
    }

    @Test
    void updateTask_shouldAllowCriticalCloseByAdmin() {
        var task = buildTask(TaskStatus.IN_PROGRESS, TaskPriority.CRITICAL);
        var dto  = buildDto(TaskStatus.DONE, TaskPriority.CRITICAL, null);

        when(projectService.findById(projectId, ownerId)).thenReturn(project);
        when(taskRepository.findByTaskIdAndProjectProjectId(taskId, projectId)).thenReturn(Optional.of(task));
        when(projectMemberRepository.findById(new ProjectMemberKey(projectId, ownerId)))
                .thenReturn(Optional.of(ownerMembership));
        when(taskRepository.save(any())).thenAnswer(i -> i.getArgument(0));
        when(userRepository.findById(ownerId)).thenReturn(Optional.of(owner));
        doNothing().when(taskHistoryService).recordChanges(any(), any(), any(), any());

        taskService.updateTask(projectId, taskId, dto, ownerId);

        verify(taskRepository).save(task);
    }

    // -------------------------------------------------------------------------
    // WIP limit
    // -------------------------------------------------------------------------

    @Test
    void createTask_shouldRejectWhenWipLimitReached() {
        var dto = buildDto(TaskStatus.IN_PROGRESS, TaskPriority.MEDIUM, memberId);

        when(projectService.findById(projectId, ownerId)).thenReturn(project);
        when(userRepository.findById(ownerId)).thenReturn(Optional.of(owner));
        when(projectMemberRepository.existsById(new ProjectMemberKey(projectId, memberId))).thenReturn(true);
        when(userRepository.findById(memberId)).thenReturn(Optional.of(member));
        when(taskRepository.countByProjectProjectIdAndAssigneeUserIdAndStatus(projectId, memberId, TaskStatus.IN_PROGRESS))
                .thenReturn(5L);

        assertThatThrownBy(() -> taskService.createTask(projectId, dto, ownerId))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("WIP limit");
    }

    @Test
    void createTask_shouldAllowWhenWipBelowLimit() {
        var dto = buildDto(TaskStatus.IN_PROGRESS, TaskPriority.MEDIUM, memberId);

        when(projectService.findById(projectId, ownerId)).thenReturn(project);
        when(userRepository.findById(ownerId)).thenReturn(Optional.of(owner));
        when(projectMemberRepository.existsById(new ProjectMemberKey(projectId, memberId))).thenReturn(true);
        when(userRepository.findById(memberId)).thenReturn(Optional.of(member));
        when(taskRepository.countByProjectProjectIdAndAssigneeUserIdAndStatus(projectId, memberId, TaskStatus.IN_PROGRESS))
                .thenReturn(4L);
        when(taskRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        taskService.createTask(projectId, dto, ownerId);

        verify(taskRepository).save(any());
    }

    // -------------------------------------------------------------------------
    // Assignee must be project member
    // -------------------------------------------------------------------------

    @Test
    void createTask_shouldRejectAssigneeNotInProject() {
        UUID outsiderId = UUID.randomUUID();
        var dto = buildDto(TaskStatus.TODO, TaskPriority.LOW, outsiderId);

        when(projectService.findById(projectId, ownerId)).thenReturn(project);
        when(userRepository.findById(ownerId)).thenReturn(Optional.of(owner));
        when(projectMemberRepository.existsById(new ProjectMemberKey(projectId, outsiderId))).thenReturn(false);

        assertThatThrownBy(() -> taskService.createTask(projectId, dto, ownerId))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("not a member");
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    private TaskModel buildTask(TaskStatus status, TaskPriority priority) {
        var task = new TaskModel();
        task.setTaskId(taskId);
        task.setTitle("Tarefa");
        task.setStatus(status);
        task.setPriority(priority);
        task.setProject(project);
        return task;
    }

    private TaskRecordDto buildDto(TaskStatus status, TaskPriority priority, UUID assigneeId) {
        return new TaskRecordDto("Tarefa", "desc", status, priority, null, assigneeId);
    }
}
