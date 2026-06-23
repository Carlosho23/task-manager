package com.taskmanager.task_manager.repositories;

import com.taskmanager.task_manager.models.ProjectModel;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.UUID;

public interface ProjectRepository extends JpaRepository<ProjectModel, UUID> {

    @Query("SELECT DISTINCT p FROM ProjectModel p JOIN p.members m WHERE m.user.userId = :userId")
    Page<ProjectModel> findAllByMemberUserId(@Param("userId") UUID userId, Pageable pageable);
}
