package com.taskmanager.task_manager.integration;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class AuthIntegrationTest extends AbstractIntegrationTest {

    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;

    // -----------------------------------------------------------------------
    // Signup
    // -----------------------------------------------------------------------

    @Test
    void signup_deveRetornar201_comDadosValidos() throws Exception {
        mockMvc.perform(post("/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(signupBody(uniqueUser(), "Teste@123"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.userId").exists())
                .andExpect(jsonPath("$.username").exists());
    }

    @Test
    void signup_deveRetornar400_comSenhaSemCaracterEspecial() throws Exception {
        // "Senha1234" não atende ao @PasswordConstraint (falta caractere especial)
        mockMvc.perform(post("/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(signupBody(uniqueUser(), "Senha1234"))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void signup_deveRetornar400_comSenhaMuitoCurta() throws Exception {
        mockMvc.perform(post("/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(signupBody(uniqueUser(), "Ab1!"))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void signup_deveRetornar400_quandoUsernameJaExistir() throws Exception {
        String username = uniqueUser();
        mockMvc.perform(post("/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(signupBody(username, "Teste@123"))))
                .andExpect(status().isCreated());

        Map<String, String> duplicado = signupBody(username, "Teste@123");
        duplicado.put("email", "outro_" + username + "@example.com");

        mockMvc.perform(post("/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(duplicado)))
                .andExpect(status().isBadRequest());
    }

    // -----------------------------------------------------------------------
    // Login
    // -----------------------------------------------------------------------

    @Test
    void login_deveRetornarToken_comCredenciaisValidas() throws Exception {
        String username = uniqueUser();
        mockMvc.perform(post("/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(signupBody(username, "Teste@123"))))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                Map.of("username", username, "password", "Teste@123"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").isNotEmpty());
    }

    @Test
    void login_deveRetornar401_comSenhaIncorreta() throws Exception {
        String username = uniqueUser();
        mockMvc.perform(post("/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(signupBody(username, "Teste@123"))))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                Map.of("username", username, "password", "Senha@Errada1"))))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void login_deveRetornar401_comUsuarioInexistente() throws Exception {
        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                Map.of("username", "nao_existe_" + UUID.randomUUID(),
                                        "password", "Teste@123"))))
                .andExpect(status().isUnauthorized());
    }

    // -----------------------------------------------------------------------
    // Helpers
    // -----------------------------------------------------------------------

    private String uniqueUser() {
        return "usr" + UUID.randomUUID().toString().replace("-", "").substring(0, 10);
    }

    private Map<String, String> signupBody(String username, String password) {
        Map<String, String> body = new HashMap<>();
        body.put("username", username);
        body.put("email", username + "@example.com");
        body.put("password", password);
        body.put("fullName", "Usuário " + username);
        return body;
    }
}
