package com.taskmanager.task_manager.services;

import com.taskmanager.task_manager.dtos.UserRecordDto;
import com.taskmanager.task_manager.enums.RoleType;
import com.taskmanager.task_manager.enums.UserStatus;
import com.taskmanager.task_manager.enums.UserType;
import com.taskmanager.task_manager.exceptions.NotFoundException;
import com.taskmanager.task_manager.models.RoleModel;
import com.taskmanager.task_manager.models.UserModel;
import com.taskmanager.task_manager.repositories.UserRepository;
import com.taskmanager.task_manager.services.impl.UserServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceImplTest {

    @Mock
    UserRepository userRepository;

    @Mock
    RoleService roleService;

    @Mock
    PasswordEncoder passwordEncoder;

    @InjectMocks
    UserServiceImpl userService;

    private UserRecordDto registrationDto;
    private RoleModel memberRole;
    private RoleModel adminRole;

    @BeforeEach
    void setUp() {
        registrationDto = new UserRecordDto(
                "joao",
                "joao@email.com",
                "Senha@123",
                null,
                "João Silva"
        );

        memberRole = new RoleModel();
        memberRole.setRoleName(RoleType.ROLE_MEMBER);

        adminRole = new RoleModel();
        adminRole.setRoleName(RoleType.ROLE_ADMIN);
    }

    // -------------------------------------------------------------------------
    // registerUser
    // -------------------------------------------------------------------------

    @Test
    void registerUser_shouldSaveUserWithMemberRoleAndActiveStatus() {
        when(roleService.findByRoleName(RoleType.ROLE_MEMBER)).thenReturn(memberRole);
        when(passwordEncoder.encode(anyString())).thenReturn("encoded-password");
        when(userRepository.save(any(UserModel.class))).thenAnswer(inv -> inv.getArgument(0));

        UserModel result = userService.registerUser(registrationDto);

        assertThat(result.getUserStatus()).isEqualTo(UserStatus.ACTIVE);
        assertThat(result.getUserType()).isEqualTo(UserType.MEMBER);
        assertThat(result.getPassword()).isEqualTo("encoded-password");
        assertThat(result.getRoles()).contains(memberRole);
        assertThat(result.getCreationDate()).isNotNull();
        assertThat(result.getLastUpdateDate()).isNotNull();
        verify(userRepository).save(any(UserModel.class));
    }

    @Test
    void registerUser_shouldEncodePassword() {
        when(roleService.findByRoleName(RoleType.ROLE_MEMBER)).thenReturn(memberRole);
        when(passwordEncoder.encode("Senha@123")).thenReturn("$2a$10$hashed");
        when(userRepository.save(any(UserModel.class))).thenAnswer(inv -> inv.getArgument(0));

        UserModel result = userService.registerUser(registrationDto);

        assertThat(result.getPassword()).isEqualTo("$2a$10$hashed");
        verify(passwordEncoder).encode("Senha@123");
    }

    // -------------------------------------------------------------------------
    // registerUserAdmin
    // -------------------------------------------------------------------------

    @Test
    void registerUserAdmin_shouldSaveUserWithAdminRoleAndAdminType() {
        when(roleService.findByRoleName(RoleType.ROLE_ADMIN)).thenReturn(adminRole);
        when(passwordEncoder.encode(anyString())).thenReturn("encoded-password");
        when(userRepository.save(any(UserModel.class))).thenAnswer(inv -> inv.getArgument(0));

        UserModel result = userService.registerUserAdmin(registrationDto);

        assertThat(result.getUserType()).isEqualTo(UserType.ADMIN);
        assertThat(result.getUserStatus()).isEqualTo(UserStatus.ACTIVE);
        assertThat(result.getRoles()).contains(adminRole);
        verify(userRepository).save(any(UserModel.class));
    }

    // -------------------------------------------------------------------------
    // findById
    // -------------------------------------------------------------------------

    @Test
    void findById_shouldReturnUserWhenFound() {
        UUID userId = UUID.randomUUID();
        UserModel user = new UserModel();
        user.setUserId(userId);

        when(userRepository.findById(userId)).thenReturn(Optional.of(user));

        Optional<UserModel> result = userService.findById(userId);

        assertThat(result).isPresent();
        assertThat(result.get().getUserId()).isEqualTo(userId);
    }

    @Test
    void findById_shouldThrowNotFoundExceptionWhenUserDoesNotExist() {
        UUID userId = UUID.randomUUID();
        when(userRepository.findById(userId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.findById(userId))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining("User not found");
    }

    // -------------------------------------------------------------------------
    // updateUser
    // -------------------------------------------------------------------------

    @Test
    void updateUser_shouldUpdateFullNameAndLastUpdateDate() {
        UserModel existing = new UserModel();
        existing.setFullName("Nome Antigo");

        UserRecordDto updateDto = new UserRecordDto(null, null, null, null, "Nome Novo");

        when(userRepository.save(any(UserModel.class))).thenAnswer(inv -> inv.getArgument(0));

        UserModel result = userService.updateUser(updateDto, existing);

        assertThat(result.getFullName()).isEqualTo("Nome Novo");
        assertThat(result.getLastUpdateDate()).isNotNull();
        verify(userRepository).save(existing);
    }

    // -------------------------------------------------------------------------
    // updatePassword
    // -------------------------------------------------------------------------

    @Test
    void updatePassword_shouldEncodeAndPersistNewPassword() {
        UserModel existing = new UserModel();
        existing.setPassword("old-hash");

        UserRecordDto passwordDto = new UserRecordDto(null, null, "NovaSenha@1", null, null);

        when(passwordEncoder.encode("NovaSenha@1")).thenReturn("new-hash");
        when(userRepository.save(any(UserModel.class))).thenAnswer(inv -> inv.getArgument(0));

        UserModel result = userService.updatePassword(passwordDto, existing);

        assertThat(result.getPassword()).isEqualTo("new-hash");
        assertThat(result.getLastUpdateDate()).isNotNull();
        verify(passwordEncoder).encode("NovaSenha@1");
        verify(userRepository).save(existing);
    }

    // -------------------------------------------------------------------------
    // existsByUsername / existsByEmail
    // -------------------------------------------------------------------------

    @Test
    void existsByUsername_shouldDelegateToRepository() {
        when(userRepository.existsByUsername("joao")).thenReturn(true);

        assertThat(userService.existsByUsername("joao")).isTrue();
        verify(userRepository).existsByUsername("joao");
    }

    @Test
    void existsByEmail_shouldDelegateToRepository() {
        when(userRepository.existsByEmail("joao@email.com")).thenReturn(false);

        assertThat(userService.existsByEmail("joao@email.com")).isFalse();
        verify(userRepository).existsByEmail("joao@email.com");
    }
}
