package com.taskmanager.task_manager.integration;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class TaskIntegrationTest extends AbstractIntegrationTest {

    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;

    private String token;
    private UUID projectId;
    private UUID userId;

    @BeforeEach
    void setUp() throws Exception {
        String username = "usr" + UUID.randomUUID().toString().replace("-", "").substring(0, 10);

        // Cadastro
        Map<String, String> signupBody = new HashMap<>();
        signupBody.put("username", username);
        signupBody.put("email", username + "@example.com");
        signupBody.put("password", "Teste@123");
        signupBody.put("fullName", "Usuário Teste");

        MvcResult signupResult = mockMvc.perform(post("/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(signupBody)))
                .andExpect(status().isCreated())
                .andReturn();

        Map<?, ?> signupResponse = objectMapper.readValue(
                signupResult.getResponse().getContentAsString(), Map.class);
        userId = UUID.fromString((String) signupResponse.get("userId"));

        // Login
        MvcResult loginResult = mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                Map.of("username", username, "password", "Teste@123"))))
                .andExpect(status().isCreated())
                .andReturn();

        Map<?, ?> loginResponse = objectMapper.readValue(
                loginResult.getResponse().getContentAsString(), Map.class);
        token = (String) loginResponse.get("token");

        // Criar projeto
        MvcResult projectResult = mockMvc.perform(post("/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", "Bearer " + token)
                        .content(objectMapper.writeValueAsString(
                                Map.of("name", "Projeto Teste", "description", "desc"))))
                .andExpect(status().isCreated())
                .andReturn();

        Map<?, ?> projectResponse = objectMapper.readValue(
                projectResult.getResponse().getContentAsString(), Map.class);
        projectId = UUID.fromString((String) projectResponse.get("projectId"));
    }

    // -----------------------------------------------------------------------
    // CRUD básico
    // -----------------------------------------------------------------------

    @Test
    void createTask_deveRetornar201_comDadosValidos() throws Exception {
        mockMvc.perform(post("/projects/" + projectId + "/tasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", "Bearer " + token)
                        .content(objectMapper.writeValueAsString(
                                taskBody("Tarefa Simples", "TODO", "MEDIUM", null))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.taskId").exists())
                .andExpect(jsonPath("$.title").value("Tarefa Simples"));
    }

    @Test
    void getTask_deveRetornar200_paraTarefaExistente() throws Exception {
        UUID taskId = createTask("TODO", "LOW", null);

        mockMvc.perform(get("/projects/" + projectId + "/tasks/" + taskId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.taskId").value(taskId.toString()));
    }

    @Test
    void deleteTask_deveRetornar204() throws Exception {
        UUID taskId = createTask("TODO", "LOW", null);

        mockMvc.perform(delete("/projects/" + projectId + "/tasks/" + taskId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());
    }

    // -----------------------------------------------------------------------
    // Regras de negócio
    // -----------------------------------------------------------------------

    @Test
    void updateTask_deveRetornar422_naTransicaoDoneParaTodo() throws Exception {
        UUID taskId = createTask("TODO", "LOW", null);
        updateTask(taskId, "DONE", "LOW", null);

        mockMvc.perform(put("/projects/" + projectId + "/tasks/" + taskId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", "Bearer " + token)
                        .content(objectMapper.writeValueAsString(
                                taskBody("Tarefa", "TODO", "LOW", null))))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void createTask_deveRetornar422_quandoLimiteWipAtingido() throws Exception {
        for (int i = 0; i < 5; i++) {
            createTask("IN_PROGRESS", "MEDIUM", userId);
        }

        mockMvc.perform(post("/projects/" + projectId + "/tasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", "Bearer " + token)
                        .content(objectMapper.writeValueAsString(
                                taskBody("Tarefa Extra", "IN_PROGRESS", "MEDIUM", userId))))
                .andExpect(status().isUnprocessableEntity());
    }

    // -----------------------------------------------------------------------
    // Filtros e buscas
    // -----------------------------------------------------------------------

    @Test
    void searchTasks_deveRetornarTarefas_comTermoCorrespondente() throws Exception {
        String sufixo = UUID.randomUUID().toString().substring(0, 8);
        String titulo = "Tarefa Busca " + sufixo;
        createTaskWithTitle(titulo, "TODO", "LOW", null);

        mockMvc.perform(get("/projects/" + projectId + "/tasks/search")
                        .param("q", sufixo)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(1))));
    }

    @Test
    void searchTasks_deveRetornarListaVazia_semCorrespondencia() throws Exception {
        mockMvc.perform(get("/projects/" + projectId + "/tasks/search")
                        .param("q", "TermoInexistente99999xyz")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    // -----------------------------------------------------------------------
    // Relatório
    // -----------------------------------------------------------------------

    @Test
    void report_deveRetornarContagensPorStatusEPrioridade() throws Exception {
        createTask("TODO", "HIGH", null);
        createTask("TODO", "MEDIUM", null);
        createTask("IN_PROGRESS", "HIGH", null);

        mockMvc.perform(get("/projects/" + projectId + "/tasks/report")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.byStatus").exists())
                .andExpect(jsonPath("$.byPriority").exists())
                .andExpect(jsonPath("$.byStatus.TODO", greaterThanOrEqualTo(2)));
    }

    // -----------------------------------------------------------------------
    // Histórico de alterações
    // -----------------------------------------------------------------------

    @Test
    void history_deveRegistrarAlteracoes_aposUpdate() throws Exception {
        UUID taskId = createTask("TODO", "LOW", null);
        updateTask(taskId, "IN_PROGRESS", "MEDIUM", null);

        mockMvc.perform(get("/projects/" + projectId + "/tasks/" + taskId + "/history")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(1))));
    }

    // -----------------------------------------------------------------------
    // Paginação e filtros de listagem
    // -----------------------------------------------------------------------

    @Test
    void listTasks_deveFiltrarPorStatus() throws Exception {
        createTask("TODO", "LOW", null);
        createTask("IN_PROGRESS", "HIGH", null);

        mockMvc.perform(get("/projects/" + projectId + "/tasks")
                        .param("status", "TODO")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.content[*].status", everyItem(equalTo("TODO"))));
    }

    // -----------------------------------------------------------------------
    // Helpers
    // -----------------------------------------------------------------------

    private UUID createTask(String status, String priority, UUID assigneeId) throws Exception {
        return createTaskWithTitle("Tarefa " + UUID.randomUUID(), status, priority, assigneeId);
    }

    private UUID createTaskWithTitle(String title, String status, String priority, UUID assigneeId)
            throws Exception {
        MvcResult result = mockMvc.perform(post("/projects/" + projectId + "/tasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", "Bearer " + token)
                        .content(objectMapper.writeValueAsString(
                                taskBody(title, status, priority, assigneeId))))
                .andExpect(status().isCreated())
                .andReturn();

        Map<?, ?> body = objectMapper.readValue(result.getResponse().getContentAsString(), Map.class);
        return UUID.fromString((String) body.get("taskId"));
    }

    private void updateTask(UUID taskId, String status, String priority, UUID assigneeId)
            throws Exception {
        mockMvc.perform(put("/projects/" + projectId + "/tasks/" + taskId)
                .contentType(MediaType.APPLICATION_JSON)
                .header("Authorization", "Bearer " + token)
                .content(objectMapper.writeValueAsString(
                        taskBody("Tarefa Atualizada", status, priority, assigneeId))));
    }

    private Map<String, Object> taskBody(String title, String status, String priority, UUID assigneeId) {
        Map<String, Object> body = new HashMap<>();
        body.put("title", title);
        body.put("description", "descricao");
        body.put("status", status);
        body.put("priority", priority);
        if (assigneeId != null) {
            body.put("assigneeId", assigneeId.toString());
        }
        return body;
    }
}
