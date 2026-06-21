package com.taskmanager.task_manager.services;


import com.taskmanager.task_manager.enums.RoleType;
import com.taskmanager.task_manager.models.RoleModel;

public interface RoleService {

    RoleModel findByRoleName(RoleType roleName);
}
