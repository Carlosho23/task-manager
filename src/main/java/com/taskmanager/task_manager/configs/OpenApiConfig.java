package com.taskmanager.task_manager.configs;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Contact;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.info.License;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import io.swagger.v3.oas.annotations.servers.Server;
import org.springframework.context.annotation.Configuration;

@Configuration
@OpenAPIDefinition(
        info = @Info(
                title = "Task Manager API",
                version = "1.0",
                description = """
                        API REST para gerenciamento de tarefas em equipes de desenvolvimento.

                        ## Funcionalidades
                        - **Autenticação** via JWT (Bearer Token)
                        - **Projetos**: criação, edição e gerenciamento de membros
                        - **Tarefas**: CRUD completo com filtros, paginação e busca textual
                        - **Relatório**: contadores de tarefas por status e prioridade
                        - **Histórico**: audit log de todas as alterações realizadas em tarefas

                        ## Regras de negócio
                        - Transição `DONE → TODO` é proibida (422)
                        - Fechar tarefa `CRITICAL` é exclusivo de ADMIN do projeto (403)
                        - Limite de 5 tarefas `IN_PROGRESS` por responsável (422)
                        - Responsável de uma tarefa deve ser membro do projeto

                        ## Autenticação
                        Após o login, inclua o token no header de todas as requisições protegidas:
                        ```
                        Authorization: Bearer <token>
                        ```
                        """,
                contact = @Contact(
                        name = "Task Manager",
                        email = "c.oliveira@nextage.com.br"
                ),
                license = @License(name = "MIT License")
        ),
        servers = {
                @Server(url = "http://localhost:8080/api", description = "Ambiente local")
        },
        security = @SecurityRequirement(name = "bearerAuth")
)
@SecurityScheme(
        name = "bearerAuth",
        type = SecuritySchemeType.HTTP,
        scheme = "bearer",
        bearerFormat = "JWT",
        description = "Token JWT obtido no endpoint POST /auth/login"
)
public class OpenApiConfig {
}
