package com.taskmanager.task_manager.services.impl;


import com.taskmanager.task_manager.enums.RoleType;
import com.taskmanager.task_manager.models.RoleModel;
import com.taskmanager.task_manager.repositories.RoleRepository;
import com.taskmanager.task_manager.services.RoleService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class RoleServiceImpl implements RoleService {

    final RoleRepository roleRepository;

    @Override
    public RoleModel findByRoleName(RoleType roleType) {
        return roleRepository.findByRoleName(roleType).orElseThrow(() -> new RuntimeException("Error: Role is not found"));
    }
}
