package com.taskmanager.task_manager.repositories;


import com.taskmanager.task_manager.enums.RoleType;
import com.taskmanager.task_manager.models.RoleModel;
import org.springframework.data.repository.Repository;

import java.util.Optional;
import java.util.UUID;

public interface RoleRepository extends Repository<RoleModel, UUID> {

    Optional<RoleModel> findByRoleName(RoleType roleName);
}