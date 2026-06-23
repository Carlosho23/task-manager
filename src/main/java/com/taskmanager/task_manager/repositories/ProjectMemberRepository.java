package com.taskmanager.task_manager.repositories;

import com.taskmanager.task_manager.models.ProjectMemberKey;
import com.taskmanager.task_manager.models.ProjectMemberModel;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProjectMemberRepository extends JpaRepository<ProjectMemberModel, ProjectMemberKey> {
}
