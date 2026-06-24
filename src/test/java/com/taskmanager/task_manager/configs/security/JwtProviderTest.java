package com.taskmanager.task_manager.configs.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class JwtProviderTest {

    private JwtProvider jwtProvider;

    // Mínimo 32 bytes para HMAC-SHA256
    private static final String SECRET =
            "chave-secreta-de-teste-com-tamanho-suficiente-para-hmac256!!";
    private static final int EXPIRATION_MS = 3_600_000;

    @BeforeEach
    void setUp() {
        jwtProvider = new JwtProvider();
        ReflectionTestUtils.setField(jwtProvider, "jwtSecret", SECRET);
        ReflectionTestUtils.setField(jwtProvider, "jwtExpirationMs", EXPIRATION_MS);
    }

    @Test
    void generateJwt_deveRetornarTokenNaoNulo() {
        String token = jwtProvider.generateJwt(buildAuth(UUID.randomUUID()));

        assertThat(token).isNotNull().isNotBlank();
    }

    @Test
    void generateJwt_tokenDeveTerTresPartes() {
        String token = jwtProvider.generateJwt(buildAuth(UUID.randomUUID()));

        assertThat(token.split("\\.")).hasSize(3);
    }

    @Test
    void validateJwt_deveRetornarTrue_paraTokenValido() {
        String token = jwtProvider.generateJwt(buildAuth(UUID.randomUUID()));

        assertThat(jwtProvider.validateJwt(token)).isTrue();
    }

    @Test
    void getSubjectJwt_deveRetornarUserIdCorreto() {
        UUID userId = UUID.randomUUID();
        String token = jwtProvider.generateJwt(buildAuth(userId));

        assertThat(jwtProvider.getSubjectJwt(token)).isEqualTo(userId.toString());
    }

    @Test
    void validateJwt_deveRetornarFalse_paraTokenMalformado() {
        assertThat(jwtProvider.validateJwt("token.invalido.aqui")).isFalse();
    }

    @Test
    void validateJwt_deveRetornarFalse_paraStringVazia() {
        assertThat(jwtProvider.validateJwt("")).isFalse();
    }

    @Test
    void validateJwt_deveRetornarFalse_paraTokenExpirado() throws InterruptedException {
        ReflectionTestUtils.setField(jwtProvider, "jwtExpirationMs", 1);
        String token = jwtProvider.generateJwt(buildAuth(UUID.randomUUID()));

        Thread.sleep(50);

        assertThat(jwtProvider.validateJwt(token)).isFalse();
    }

    @Test
    void validateJwt_deveRetornarFalse_paraTokenAssinadoComChaveDiferente() {
        JwtProvider outroProvider = new JwtProvider();
        ReflectionTestUtils.setField(outroProvider, "jwtSecret",
                "outra-chave-completamente-diferente-para-assinatura-invalida!!");
        ReflectionTestUtils.setField(outroProvider, "jwtExpirationMs", EXPIRATION_MS);

        String tokenDeOutro = outroProvider.generateJwt(buildAuth(UUID.randomUUID()));

        assertThat(jwtProvider.validateJwt(tokenDeOutro)).isFalse();
    }

    private Authentication buildAuth(UUID userId) {
        var userDetails = new UserDetailsImpl(
                userId,
                "Usuário Teste",
                "teste@example.com",
                "senha",
                "usuarioteste",
                List.of(new SimpleGrantedAuthority("ROLE_MEMBER"))
        );
        return new UsernamePasswordAuthenticationToken(
                userDetails, null, userDetails.getAuthorities());
    }
}
