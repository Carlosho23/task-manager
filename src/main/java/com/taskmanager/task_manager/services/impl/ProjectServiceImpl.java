package com.taskmanager.task_manager.services.impl;

import com.taskmanager.task_manager.dtos.AddMemberRecordDto;
import com.taskmanager.task_manager.dtos.ProjectRecordDto;
import com.taskmanager.task_manager.enums.ProjectRole;
import com.taskmanager.task_manager.exceptions.ConflictException;
import com.taskmanager.task_manager.exceptions.ForbiddenException;
import com.taskmanager.task_manager.exceptions.NotFoundException;
import com.taskmanager.task_manager.models.ProjectMemberKey;
import com.taskmanager.task_manager.models.ProjectMemberModel;
import com.taskmanager.task_manager.models.ProjectModel;
import com.taskmanager.task_manager.repositories.ProjectMemberRepository;
import com.taskmanager.task_manager.repositories.ProjectRepository;
import com.taskmanager.task_manager.repositories.UserRepository;
import com.taskmanager.task_manager.services.ProjectService;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ProjectServiceImpl implements ProjectService {

    final ProjectRepository projectRepository;
    final ProjectMemberRepository projectMemberRepository;
    final UserRepository userRepository;

    @Override
    @Transactional
    public ProjectModel createProject(ProjectRecordDto dto, UUID ownerId) {
        var owner = userRepository.findById(ownerId)
                .orElseThrow(() -> new NotFoundException("Error: User not found"));

        var project = new ProjectModel();
        project.setName(dto.name());
        project.setDescription(dto.description());
        project.setOwner(owner);
        project.setCreationDate(LocalDateTime.now(ZoneId.of("UTC")));
        project.setLastUpdateDate(LocalDateTime.now(ZoneId.of("UTC")));
        projectRepository.save(project);

        // Quem cria o projeto entra automaticamente como ADMIN
        var memberKey = new ProjectMemberKey(project.getProjectId(), ownerId);
        var member = new ProjectMemberModel();
        member.setId(memberKey);
        member.setProject(project);
        member.setUser(owner);
        member.setRole(ProjectRole.ADMIN);
        projectMemberRepository.save(member);

        return project;
    }

    @Override
    @Transactional
    public Page<ProjectModel> findAllByMember(UUID userId, Pageable pageable) {
        // Retorna apenas projetos dos quais o usuário é membro, sem vazar projetos de outros
        return projectRepository.findAllByMemberUserId(userId, pageable);
    }

    @Override
    public ProjectModel findById(UUID projectId, UUID currentUserId) {
        var project = projectRepository.findById(projectId)
                .orElseThrow(() -> new NotFoundException("Error: Project not found"));

        // Retorna 404 mesmo quando o projeto existe mas o usuário não é membro —
        // evita que um usuário descubra IDs de projetos alheios por enumeração
        if (!projectMemberRepository.existsById(new ProjectMemberKey(projectId, currentUserId))) {
            throw new NotFoundException("Error: Project not found");
        }

        return project;
    }

    @Override
    @Transactional
    public ProjectModel updateProject(UUID projectId, ProjectRecordDto dto, UUID currentUserId) {
        var project = findById(projectId, currentUserId);

        // Edição restrita a ADMIN; MEMBER pode ler mas não alterar
        requireAdminRole(projectId, currentUserId, "Only project admins can update the project");

        project.setName(dto.name());
        project.setDescription(dto.description());
        project.setLastUpdateDate(LocalDateTime.now(ZoneId.of("UTC")));

        return projectRepository.save(project);
    }

    @Override
    @Transactional
    public void deleteProject(UUID projectId, UUID currentUserId) {
        var project = findById(projectId, currentUserId);

        // Exclusão exclusiva do dono — mesmo ADMIN não pode apagar o projeto de outro
        if (!project.getOwner().getUserId().equals(currentUserId)) {
            throw new ForbiddenException("Error: Only the project owner can delete the project");
        }

        projectRepository.delete(project);
    }

    @Override
    @Transactional
    public ProjectMemberModel addMember(UUID projectId, AddMemberRecordDto dto, UUID currentUserId) {
        var project = findById(projectId, currentUserId);

        requireAdminRole(projectId, currentUserId, "Only project admins can add members");

        var newUser = userRepository.findById(dto.userId())
                .orElseThrow(() -> new NotFoundException("Error: User not found"));

        var memberKey = new ProjectMemberKey(projectId, dto.userId());
        if (projectMemberRepository.existsById(memberKey)) {
            throw new ConflictException("Error: User is already a member of this project");
        }

        var member = new ProjectMemberModel();
        member.setId(memberKey);
        member.setProject(project);
        member.setUser(newUser);
        // Se o papel não for informado, assume MEMBER por padrão
        member.setRole(dto.role() != null ? dto.role() : ProjectRole.MEMBER);

        return projectMemberRepository.save(member);
    }

    @Override
    @Transactional
    public void removeMember(UUID projectId, UUID userId, UUID currentUserId) {
        var project = findById(projectId, currentUserId);

        requireAdminRole(projectId, currentUserId, "Only project admins can remove members");

        // Dono não pode ser removido — o projeto ficaria sem responsável
        if (project.getOwner().getUserId().equals(userId)) {
            throw new ForbiddenException("Error: Cannot remove the project owner");
        }

        var memberKey = new ProjectMemberKey(projectId, userId);
        if (!projectMemberRepository.existsById(memberKey)) {
            throw new NotFoundException("Error: User is not a member of this project");
        }

        projectMemberRepository.deleteById(memberKey);
    }

    @Override
    @Transactional
    public List<ProjectMemberModel> getMembers(UUID projectId, UUID currentUserId) {
        // Verifica acesso antes de listar — membro não enxerga projeto alheio
        findById(projectId, currentUserId);
        return projectMemberRepository.findByIdProjectId(projectId);
    }

    private void requireAdminRole(UUID projectId, UUID userId, String errorMessage) {
        var memberKey = new ProjectMemberKey(projectId, userId);
        var member = projectMemberRepository.findById(memberKey)
                .orElseThrow(() -> new ForbiddenException("Error: Access denied"));

        if (member.getRole() != ProjectRole.ADMIN) {
            throw new ForbiddenException(errorMessage);
        }
    }
}
