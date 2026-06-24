package com.taskmanager.task_manager.services;

import com.taskmanager.task_manager.dtos.AddMemberRecordDto;
import com.taskmanager.task_manager.dtos.ProjectRecordDto;
import com.taskmanager.task_manager.models.ProjectMemberModel;
import com.taskmanager.task_manager.models.ProjectModel;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.UUID;

public interface ProjectService {

    ProjectModel createProject(ProjectRecordDto dto, UUID ownerId);

    Page<ProjectModel> findAllByMember(UUID userId, Pageable pageable);

    ProjectModel findById(UUID projectId, UUID currentUserId);

    ProjectModel updateProject(UUID projectId, ProjectRecordDto dto, UUID currentUserId);

    void deleteProject(UUID projectId, UUID currentUserId);

    ProjectMemberModel addMember(UUID projectId, AddMemberRecordDto dto, UUID currentUserId);

    void removeMember(UUID projectId, UUID userId, UUID currentUserId);

    List<ProjectMemberModel> getMembers(UUID projectId, UUID currentUserId);
}
