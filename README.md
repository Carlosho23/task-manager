# Task Manager API

Sistema de gerenciamento de tarefas para equipes de desenvolvimento.

## Stack

| Camada | Tecnologia |
|---|---|
| Backend | Java 21 + Spring Boot 3.5 |
| Banco de dados | PostgreSQL 16 |
| Migrations | Flyway |
| Autenticação | JWT (jjwt) |
| Cache | Caffeine |
| Documentação | SpringDoc OpenAPI 3 (Swagger UI) |
| Testes | JUnit 5 + Mockito + Testcontainers |
| Frontend | Angular 16 + Angular Signals |

---

## Pré-requisitos

- Java 21+
- Docker e Docker Compose
- Node.js 18+ e npm (para o frontend)

---

## Setup — Backend

### 1. Suba o banco de dados

```bash
docker-compose up -d
```

Isso inicializa um PostgreSQL 16 na porta `5432` com banco `taskmanager`, usuário `taskmanager` e senha `taskmanager`.

### 2. Configure as variáveis de ambiente

Exporte as variáveis antes de iniciar a aplicação:

```bash
# Linux / macOS
export DB_URL=jdbc:postgresql://localhost:5432/taskmanager
export DB_USER=taskmanager
export DB_PASSWORD=taskmanager
export JWT_SECRET=minha-chave-secreta-com-pelo-menos-32-caracteres-aqui
export JWT_EXPIRATION=3600000
```

```powershell
# Windows (PowerShell)
$env:DB_URL      = "jdbc:postgresql://localhost:5432/taskmanager"
$env:DB_USER     = "taskmanager"
$env:DB_PASSWORD = "taskmanager"
$env:JWT_SECRET  = "minha-chave-secreta-com-pelo-menos-32-caracteres-aqui"
$env:JWT_EXPIRATION = "3600000"
```

| Variável | Descrição | Exemplo |
|---|---|---|
| `DB_URL` | JDBC URL do PostgreSQL | `jdbc:postgresql://localhost:5432/taskmanager` |
| `DB_USER` | Usuário do banco | `taskmanager` |
| `DB_PASSWORD` | Senha do banco | `taskmanager` |
| `JWT_SECRET` | Chave HMAC-SHA256 (mín. 32 chars) | `minha-chave-secreta-...` |
| `JWT_EXPIRATION` | Validade do token em ms | `3600000` (1 hora) |

### 3. Inicie o backend

```bash
./mvnw spring-boot:run
```

A API estará disponível em `http://localhost:8080/api`.

---

## Setup — Frontend

```bash
cd ../task-manager-frontend
npm install
npm start
```

O frontend estará disponível em `http://localhost:4200`.  
Requisições para `/api` são redirecionadas automaticamente para `http://localhost:8080` via proxy (`proxy.conf.json`).

---

## Documentação da API

Com o backend rodando, acesse:

- **Swagger UI:** `http://localhost:8080/swagger-ui.html`
- **OpenAPI JSON:** `http://localhost:8080/api/api-docs`

---

## Executar os testes

```bash
./mvnw test
```

Os testes de integração sobem um PostgreSQL isolado via **Testcontainers** — é necessário ter o Docker rodando.

```
JwtProviderTest          8 testes  — unitários, sem Spring context
AuthIntegrationTest      7 testes  — endpoints de auth com MockMvc + PostgreSQL
TaskIntegrationTest     10 testes  — CRUD, filtros, WIP, histórico
TaskServiceImplTest      7 testes  — regras de negócio com Mockito
UserServiceImplTest      9 testes  — cadastro e validações com Mockito
UserValidatorTest        4 testes  — validação de username e e-mail
─────────────────────────────────
Total                   46 testes  — 0 falhas
```

---

## Endpoints principais

| Método | Endpoint | Descrição | Auth |
|---|---|---|---|
| POST | `/api/auth/signup` | Cadastrar usuário | ❌ |
| POST | `/api/auth/login` | Autenticar e obter JWT | ❌ |
| GET | `/api/projects` | Listar projetos (paginado) | ✅ |
| POST | `/api/projects` | Criar projeto | ✅ |
| POST | `/api/projects/{id}/members` | Adicionar membro | ✅ ADMIN |
| GET | `/api/projects/{id}/tasks` | Listar tarefas (filtros + paginação) | ✅ |
| POST | `/api/projects/{id}/tasks` | Criar tarefa | ✅ |
| PUT | `/api/projects/{id}/tasks/{tid}` | Atualizar tarefa | ✅ |
| DELETE | `/api/projects/{id}/tasks/{tid}` | Excluir tarefa | ✅ |
| GET | `/api/projects/{id}/tasks/search?q=texto` | Busca textual | ✅ |
| GET | `/api/projects/{id}/tasks/report` | Relatório por status e prioridade | ✅ |
| GET | `/api/projects/{id}/tasks/{tid}/history` | Histórico de alterações | ✅ |

---

## Regras de negócio

1. **Transição de status proibida:** `DONE → TODO` retorna HTTP 422.
2. **Tarefas CRITICAL:** somente membros com papel `ADMIN` podem mover para `DONE` (HTTP 403 para `MEMBER`).
3. **Limite WIP:** máximo de 5 tarefas `IN_PROGRESS` por responsável — HTTP 422 ao tentar criar/atualizar a 6ª.
4. **Responsável válido:** o `assigneeId` deve ser membro do projeto — HTTP 404 caso contrário.
5. **Isolamento por projeto:** membros só enxergam projetos dos quais fazem parte.

---

## Decisões técnicas

### PostgreSQL em vez de H2
Banco em produção é PostgreSQL. Usar H2 em memória nos testes criaria uma camada de abstração falsa — tipos, constraints e comportamento de lock diferem. Com Testcontainers, os testes sobem um PostgreSQL real e descartável, eliminando essa divergência.

### Caffeine em vez de Redis
Cache em memória é suficiente para o escopo do desafio e não exige infraestrutura adicional. As listagens de tarefas e o endpoint de relatório são cacheados por 5 minutos com `@Cacheable`; escritas invalidam o cache via `@CacheEvict`. A troca por Redis seria transparente ao código — basta trocar o `spring.cache.type`.

### Flyway para migrations
Rastreabilidade total do schema em código versionado. Cada versão do banco tem um script `V{n}__descrição.sql` reproduzível em qualquer ambiente.

### ProblemDetail / envelope de erro próprio
`ErrorRecordResponse` retorna `{ code, message, errorsDetails }` em todas as respostas de erro, garantindo um contrato previsível para o frontend. Erros de validação (HTTP 400) populam `errorsDetails` com o mapa campo → mensagem.

### Audit log por campo
`TaskHistory` registra uma entrada por campo alterado (`field`, `oldValue`, `newValue`), permitindo rastrear exatamente o que mudou, quem mudou e quando — granularidade útil para debugging e auditoria.

### Testcontainers com padrão Singleton
O container PostgreSQL é iniciado uma única vez via bloco `static {}` na classe base `AbstractIntegrationTest`, permanecendo ativo durante toda a execução da suite.

---


## Estrutura do projeto

```
task-manager/
├── src/main/java/com/taskmanager/
│   ├── configs/          # OpenApi, Security, Cache, Date
│   │   └── security/     # JwtProvider, JwtFilter, WebSecurityConfig
│   ├── controllers/      # AuthenticationController, ProjectController, TaskController
│   ├── dtos/             # Records de request e response
│   ├── enums/            # TaskStatus, TaskPriority, ProjectRole
│   ├── exceptions/       # GlobalExceptionHandler, exceções de domínio
│   ├── models/           # Entidades JPA
│   ├── repositories/     # Spring Data JPA + TaskSpecification
│   ├── services/         # Interfaces e implementações
│   └── validations/      # PasswordConstraint, UserValidator
├── src/main/resources/
│   ├── application.yml
│   └── db/migration/     # Scripts Flyway V1–V4
└── src/test/java/
    ├── integration/      # AbstractIntegrationTest, AuthIntegrationTest, TaskIntegrationTest
    ├── configs/security/ # JwtProviderTest
    ├── services/         # TaskServiceImplTest, UserServiceImplTest
    └── validations/      # UserValidatorTest

task-manager-frontend/
└── src/app/
    ├── core/             # AuthService, ProjectService, TaskService, interceptors, guards
    ├── features/
    │   ├── auth/         # LoginComponent (cadastro + login)
    │   ├── projects/     # ProjectListComponent, ProjectDetailComponent
    │   └── tasks/        # TaskBoardComponent, TaskFormComponent, TaskHistoryComponent
    └── shared/           # ToastComponent e utilitários
```
