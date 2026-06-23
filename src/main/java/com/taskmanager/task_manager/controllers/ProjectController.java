package com.taskmanager.task_manager.controllers;

import com.taskmanager.task_manager.configs.security.AuthenticationCurrentUserService;
import com.taskmanager.task_manager.dtos.AddMemberRecordDto;
import com.taskmanager.task_manager.dtos.ProjectRecordDto;
import com.taskmanager.task_manager.models.ProjectMemberModel;
import com.taskmanager.task_manager.models.ProjectModel;
import com.taskmanager.task_manager.services.ProjectService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@Log4j2
@RestController
@RequiredArgsConstructor
@RequestMapping("/projects")
public class ProjectController {

    final ProjectService projectService;
    final AuthenticationCurrentUserService authCurrentUserService;

    @GetMapping
    public ResponseEntity<Page<ProjectModel>> getAllProjects(Pageable pageable) {
        UUID currentUserId = authCurrentUserService.getCurrentUser().getUserId();
        log.debug("GET getAllProjects userId: {}", currentUserId);
        return ResponseEntity.ok(projectService.findAllByMember(currentUserId, pageable));
    }

    @PostMapping
    public ResponseEntity<ProjectModel> createProject(@RequestBody @Valid ProjectRecordDto dto) {
        UUID currentUserId = authCurrentUserService.getCurrentUser().getUserId();
        log.debug("POST createProject userId: {} dto: {}", currentUserId, dto);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(projectService.createProject(dto, currentUserId));
    }

    @GetMapping("/{projectId}")
    public ResponseEntity<ProjectModel> getProject(@PathVariable UUID projectId) {
        UUID currentUserId = authCurrentUserService.getCurrentUser().getUserId();
        log.debug("GET getProject projectId: {} userId: {}", projectId, currentUserId);
        return ResponseEntity.ok(projectService.findById(projectId, currentUserId));
    }

    @PutMapping("/{projectId}")
    public ResponseEntity<ProjectModel> updateProject(@PathVariable UUID projectId,
                                                      @RequestBody @Valid ProjectRecordDto dto) {
        UUID currentUserId = authCurrentUserService.getCurrentUser().getUserId();
        log.debug("PUT updateProject projectId: {} userId: {}", projectId, currentUserId);
        return ResponseEntity.ok(projectService.updateProject(projectId, dto, currentUserId));
    }

    @DeleteMapping("/{projectId}")
    public ResponseEntity<Void> deleteProject(@PathVariable UUID projectId) {
        UUID currentUserId = authCurrentUserService.getCurrentUser().getUserId();
        log.debug("DELETE deleteProject projectId: {} userId: {}", projectId, currentUserId);
        projectService.deleteProject(projectId, currentUserId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{projectId}/members")
    public ResponseEntity<ProjectMemberModel> addMember(@PathVariable UUID projectId,
                                                        @RequestBody @Valid AddMemberRecordDto dto) {
        UUID currentUserId = authCurrentUserService.getCurrentUser().getUserId();
        log.debug("POST addMember projectId: {} dto: {}", projectId, dto);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(projectService.addMember(projectId, dto, currentUserId));
    }

    @DeleteMapping("/{projectId}/members/{userId}")
    public ResponseEntity<Void> removeMember(@PathVariable UUID projectId,
                                             @PathVariable UUID userId) {
        UUID currentUserId = authCurrentUserService.getCurrentUser().getUserId();
        log.debug("DELETE removeMember projectId: {} userId: {}", projectId, userId);
        projectService.removeMember(projectId, userId, currentUserId);
        return ResponseEntity.noContent().build();
    }
}
