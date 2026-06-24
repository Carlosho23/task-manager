package com.taskmanager.task_manager.integration;

import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;

/**
 * Usa o padrão singleton do Testcontainers: o container inicia uma única vez via
 * bloco static e permanece ativo durante todo o ciclo de testes na JVM, evitando
 * que o Spring Test Context Cache aponte para um container já encerrado.
 */
@SpringBootTest
@AutoConfigureMockMvc
public abstract class AbstractIntegrationTest {

    static final PostgreSQLContainer<?> postgres;

    static {
        postgres = new PostgreSQLContainer<>("postgres:16-alpine")
                .withDatabaseName("taskmanager_test")
                .withUsername("tm_user")
                .withPassword("tm_pass");
        postgres.start();
    }

    @DynamicPropertySource
    static void registerProperties(DynamicPropertyRegistry registry) {
        registry.add("DB_URL",      postgres::getJdbcUrl);
        registry.add("DB_USER",     postgres::getUsername);
        registry.add("DB_PASSWORD", postgres::getPassword);
        registry.add("JWT_SECRET",
                () -> "chave-secreta-de-testes-de-integracao-com-256bits-suficientes!!");
        registry.add("JWT_EXPIRATION", () -> "3600000");
    }
}
