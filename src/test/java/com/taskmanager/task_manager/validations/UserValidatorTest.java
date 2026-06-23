package com.taskmanager.task_manager.validations;

import com.taskmanager.task_manager.dtos.UserRecordDto;
import com.taskmanager.task_manager.services.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.Errors;
import org.springframework.validation.Validator;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserValidatorTest {

    @Mock
    Validator springValidator;

    @Mock
    UserService userService;

    UserValidator userValidator;

    private UserRecordDto dto;
    private Errors errors;

    @BeforeEach
    void setUp() {
        userValidator = new UserValidator(springValidator, userService);

        dto = new UserRecordDto("joao", "joao@email.com", "Senha@123", null, "João Silva");
        errors = new BeanPropertyBindingResult(dto, "userRecordDto");
    }

    @Test
    void validate_shouldRejectUsernameWhenAlreadyTaken() {
        when(userService.existsByUsername("joao")).thenReturn(true);

        userValidator.validate(dto, errors);

        assertThat(errors.hasFieldErrors("username")).isTrue();
        assertThat(errors.getFieldError("username").getCode()).isEqualTo("usernameConflict");
    }

    @Test
    void validate_shouldRejectEmailWhenAlreadyTaken() {
        when(userService.existsByUsername("joao")).thenReturn(false);
        when(userService.existsByEmail("joao@email.com")).thenReturn(true);

        userValidator.validate(dto, errors);

        assertThat(errors.hasFieldErrors("email")).isTrue();
        assertThat(errors.getFieldError("email").getCode()).isEqualTo("emailConflict");
    }

    @Test
    void validate_shouldPassWhenUsernameAndEmailAreAvailable() {
        when(userService.existsByUsername("joao")).thenReturn(false);
        when(userService.existsByEmail("joao@email.com")).thenReturn(false);

        userValidator.validate(dto, errors);

        assertThat(errors.hasErrors()).isFalse();
    }

    @Test
    void validate_shouldSkipServiceChecksWhenSpringValidationFails() {
        // Simula erro de bean validation (ex: campo obrigatório vazio)
        doAnswer(inv -> {
            Errors e = inv.getArgument(1);
            e.rejectValue("username", "NotBlank", "Username is mandatory");
            return null;
        }).when(springValidator).validate(any(), any(Errors.class));

        userValidator.validate(dto, errors);

        // Não deve chamar o serviço se já há erros de validação
        verify(userService, never()).existsByUsername(any());
        verify(userService, never()).existsByEmail(any());
    }
}
