package com.taskmanager.task_manager.controllers;

import com.fasterxml.jackson.annotation.JsonView;
import com.taskmanager.task_manager.configs.security.JwtProvider;
import com.taskmanager.task_manager.dtos.JwtRecordDto;
import com.taskmanager.task_manager.dtos.LoginRecordDto;
import com.taskmanager.task_manager.dtos.UserRecordDto;
import com.taskmanager.task_manager.exceptions.ErrorRecordResponse;
import com.taskmanager.task_manager.services.UserService;
import com.taskmanager.task_manager.validations.UserValidator;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.validation.Errors;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@Log4j2
@RestController
@RequiredArgsConstructor
@RequestMapping("/auth")
@Tag(name = "Autenticação", description = "Cadastro e autenticação de usuários")
public class AuthenticationController {

    final UserService userService;
    final UserValidator userValidator;
    final AuthenticationManager authenticationManager;
    final JwtProvider jwtProvider;

    @PostMapping("/signup")
    @SecurityRequirements
    @Operation(
            summary = "Cadastrar usuário",
            description = """
                    Cria uma nova conta de usuário com perfil padrão (MEMBER).
                    
                    **Requisitos da senha:** 6–20 caracteres, ao menos uma letra maiúscula,
                    uma minúscula, um dígito e um caractere especial.
                    """
    )
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Usuário cadastrado com sucesso"),
            @ApiResponse(responseCode = "400", description = "Dados inválidos ou senha fora do padrão",
                    content = @Content(schema = @Schema(implementation = ErrorRecordResponse.class))),
            @ApiResponse(responseCode = "409", description = "Username ou e-mail já cadastrado",
                    content = @Content(schema = @Schema(implementation = ErrorRecordResponse.class)))
    })
    public ResponseEntity<Object> registerUser(
            @RequestBody @Validated(UserRecordDto.UserView.RegistrationPost.class)
            @JsonView(UserRecordDto.UserView.RegistrationPost.class) UserRecordDto userRecordDto,
            Errors errors) {
        log.debug("POST registerUser UserRecordDto received: {}", userRecordDto);
        userValidator.validate(userRecordDto, errors);
        if (errors.hasErrors()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errors.getAllErrors());
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(userService.registerUser(userRecordDto));
    }

    @PostMapping("/login")
    @SecurityRequirements
    @Operation(
            summary = "Autenticar usuário",
            description = "Valida as credenciais e retorna um token JWT para uso nas demais requisições."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Autenticação bem-sucedida — token JWT retornado"),
            @ApiResponse(responseCode = "400", description = "Corpo da requisição inválido",
                    content = @Content(schema = @Schema(implementation = ErrorRecordResponse.class))),
            @ApiResponse(responseCode = "401", description = "Credenciais inválidas",
                    content = @Content(schema = @Schema(implementation = ErrorRecordResponse.class)))
    })
    public ResponseEntity<JwtRecordDto> authenticateUser(@RequestBody @Valid LoginRecordDto loginRecordDto) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(loginRecordDto.username(), loginRecordDto.password()));
        SecurityContextHolder.getContext().setAuthentication(authentication);
        return ResponseEntity.status(HttpStatus.CREATED).body(new JwtRecordDto(jwtProvider.generateJwt(authentication)));
    }

    @PostMapping("/signup/admin/usr")
    @Operation(
            summary = "Cadastrar administrador",
            description = "Cria uma conta com perfil ADMIN. Requer que o solicitante já seja um administrador."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Administrador cadastrado com sucesso"),
            @ApiResponse(responseCode = "400", description = "Dados inválidos",
                    content = @Content(schema = @Schema(implementation = ErrorRecordResponse.class))),
            @ApiResponse(responseCode = "401", description = "Não autenticado",
                    content = @Content(schema = @Schema(implementation = ErrorRecordResponse.class))),
            @ApiResponse(responseCode = "409", description = "Username ou e-mail já cadastrado",
                    content = @Content(schema = @Schema(implementation = ErrorRecordResponse.class)))
    })
    public ResponseEntity<Object> registerUserAdmin(
            @RequestBody @Validated(UserRecordDto.UserView.RegistrationPost.class)
            @JsonView(UserRecordDto.UserView.RegistrationPost.class) UserRecordDto userRecordDto,
            Errors errors) {
        userValidator.validate(userRecordDto, errors);
        if (errors.hasErrors()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errors.getAllErrors());
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(userService.registerUserAdmin(userRecordDto));
    }
}
