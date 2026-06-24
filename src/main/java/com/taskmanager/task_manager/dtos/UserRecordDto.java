package com.taskmanager.task_manager.dtos;

import com.fasterxml.jackson.annotation.JsonView;
import com.taskmanager.task_manager.validations.PasswordConstraint;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "Dados do usuário para cadastro ou atualização")
public record UserRecordDto(
        @NotBlank(groups = UserView.RegistrationPost.class, message = "Username is mandatory")
        @Size(min = 4, max = 50, groups = UserView.RegistrationPost.class, message = "Size must be between 4 and 50")
        @JsonView(UserView.RegistrationPost.class)
        @Schema(description = "Nome de usuário único (4–50 caracteres)", example = "joao.silva", minLength = 4, maxLength = 50)
        String username,

        @NotBlank(groups = UserView.RegistrationPost.class, message = "Email is mandatory")
        @Email(groups = UserView.RegistrationPost.class, message = "Email must be in the expected format")
        @JsonView(UserView.RegistrationPost.class)
        @Schema(description = "Endereço de e-mail válido e único", example = "joao.silva@empresa.com")
        String email,

        @NotBlank(groups = {UserView.RegistrationPost.class, UserView.PasswordPut.class}, message = "Password is mandatory")
        @Size(min = 6, max = 20, groups = {UserView.RegistrationPost.class, UserView.PasswordPut.class}, message = "Size must be between 6 and 20")
        @PasswordConstraint(groups = {UserView.RegistrationPost.class, UserView.PasswordPut.class})
        @JsonView({UserView.RegistrationPost.class, UserView.PasswordPut.class})
        @Schema(description = "Senha (6–20 chars, ao menos 1 maiúscula, 1 minúscula, 1 dígito e 1 caractere especial)",
                example = "Senha@123", minLength = 6, maxLength = 20)
        String password,

        @NotBlank(groups = UserView.PasswordPut.class, message = "Old is mandatory")
        @Size(min = 6, max = 20, groups = UserView.PasswordPut.class, message = "Size must be between 6 and 20")
        @PasswordConstraint(groups = {UserView.PasswordPut.class})
        @JsonView(UserView.PasswordPut.class)
        @Schema(description = "Senha atual (obrigatória ao alterar senha)", example = "SenhaAntiga@1")
        String oldPassword,

        @NotBlank(groups = {UserView.RegistrationPost.class, UserView.UserPut.class}, message = "Full Name is mandatory")
        @JsonView({UserView.RegistrationPost.class, UserView.UserPut.class})
        @Schema(description = "Nome completo do usuário", example = "João da Silva")
        String fullName
) {
    public interface UserView {
        interface RegistrationPost {}
        interface UserPut {}
        interface PasswordPut {}
    }
}
