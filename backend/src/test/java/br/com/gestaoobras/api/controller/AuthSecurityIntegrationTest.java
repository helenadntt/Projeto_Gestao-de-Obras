package br.com.gestaoobras.api.controller;

import br.com.gestaoobras.api.domain.entity.Usuario;
import br.com.gestaoobras.api.domain.enums.PerfilUsuario;
import br.com.gestaoobras.api.repository.UsuarioRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Map;
import java.util.UUID;

import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Testes ponta a ponta da camada de segurança usando tokens JWT reais (sem contexto simulado). */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthSecurityIntegrationTest {

    private static final String SENHA = "senha-forte-123";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private String emailUsuario;
    private String emailAdmin;

    @BeforeEach
    void setup() {
        String sufixo = UUID.randomUUID().toString().substring(0, 8);
        emailUsuario = "usuario-" + sufixo + "@teste.local";
        emailAdmin = "admin-" + sufixo + "@teste.local";
        criar(emailUsuario, PerfilUsuario.USUARIO);
        criar(emailAdmin, PerfilUsuario.ADMIN);
    }

    @Test
    void bootstrapCriaPrimeiroAdminAPartirDasVariaveis() {
        Usuario admin = usuarioRepository.findByEmailIgnoreCase("admin@teste.local").orElseThrow();
        org.assertj.core.api.Assertions.assertThat(admin.getPerfil()).isEqualTo(PerfilUsuario.ADMIN);
        org.assertj.core.api.Assertions.assertThat(passwordEncoder.matches("senha-admin-teste", admin.getSenhaHash())).isTrue();
    }

    @Test
    void semTokenRetorna401ComCorpoPadronizado() throws Exception {
        mockMvc.perform(get("/obras"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status", is(401)))
                .andExpect(jsonPath("$.message", notNullValue()));
    }

    @Test
    void tokenInvalidoRetorna401() throws Exception {
        mockMvc.perform(get("/obras").header(HttpHeaders.AUTHORIZATION, "Bearer abc.def.ghi"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void rotasPublicasNaoExigemToken() throws Exception {
        mockMvc.perform(get("/configuracoes/aparencia")).andExpect(status().isOk());
        mockMvc.perform(get("/actuator/health")).andExpect(status().isOk());
    }

    @Test
    void loginValidoPermiteAcessarApiEConsultarMe() throws Exception {
        String token = login(emailUsuario, SENHA);

        mockMvc.perform(get("/obras").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk());
        mockMvc.perform(get("/auth/me").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email", is(emailUsuario)))
                .andExpect(jsonPath("$.perfil", is("USUARIO")));
    }

    @Test
    void loginComSenhaErradaRetorna401SemRevelarSeOEmailExiste() throws Exception {
        mockMvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("email", emailUsuario, "senha", "errada-123"))))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message", is("E-mail ou senha inválidos.")));

        mockMvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("email", "nao-existe@teste.local", "senha", "errada-123"))))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message", is("E-mail ou senha inválidos.")));
    }

    @Test
    void usuarioComumNaoAcessaRotasDeAdmin() throws Exception {
        String token = login(emailUsuario, SENHA);
        String bearer = "Bearer " + token;

        mockMvc.perform(get("/usuarios").header(HttpHeaders.AUTHORIZATION, bearer))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status", is(403)));
        mockMvc.perform(put("/configuracoes/aparencia").header(HttpHeaders.AUTHORIZATION, bearer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("nomeEmpresa", "X", "corPrimaria", "#000000", "temaPadrao", "CLARO"))))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete("/obras/999").header(HttpHeaders.AUTHORIZATION, bearer))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminGerenciaUsuarios() throws Exception {
        String bearer = "Bearer " + login(emailAdmin, SENHA);
        String novoEmail = "novo-" + UUID.randomUUID().toString().substring(0, 6) + "@teste.local";

        mockMvc.perform(post("/usuarios").header(HttpHeaders.AUTHORIZATION, bearer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("nome", "Novo", "email", novoEmail, "senha", "12345678", "perfil", "USUARIO"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email", is(novoEmail)));

        mockMvc.perform(post("/usuarios").header(HttpHeaders.AUTHORIZATION, bearer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("nome", "Dup", "email", novoEmail.toUpperCase(), "senha", "12345678", "perfil", "USUARIO"))))
                .andExpect(status().isConflict());
    }

    @Test
    void desativarUsuarioRevogaTokenJaEmitido() throws Exception {
        String tokenUsuario = login(emailUsuario, SENHA);
        String bearerAdmin = "Bearer " + login(emailAdmin, SENHA);
        Long id = usuarioRepository.findByEmailIgnoreCase(emailUsuario).orElseThrow().getId();

        mockMvc.perform(put("/usuarios/" + id).header(HttpHeaders.AUTHORIZATION, bearerAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("nome", "Usuario", "perfil", "USUARIO", "ativo", false))))
                .andExpect(status().isOk());

        mockMvc.perform(get("/obras").header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenUsuario))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void trocarSenhaInvalidaTokensAntigos() throws Exception {
        String tokenAntigo = login(emailUsuario, SENHA);
        Thread.sleep(1100); // o "iat" do JWT tem precisão de segundos

        String resposta = mockMvc.perform(put("/auth/senha").header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenAntigo)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("senhaAtual", SENHA, "novaSenha", "outra-senha-456"))))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String tokenNovo = objectMapper.readTree(resposta).get("token").asText();

        mockMvc.perform(get("/obras").header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenAntigo))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/obras").header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenNovo))
                .andExpect(status().isOk());
    }

    @Test
    void naoPermiteRemoverUltimoAdminAtivo() throws Exception {
        // Desativa todos os outros admins para isolar o cenário.
        usuarioRepository.findAll().stream()
                .filter(u -> u.isAdmin() && !u.getEmail().equals(emailAdmin))
                .forEach(u -> { u.setAtivo(false); usuarioRepository.save(u); });
        String bearer = "Bearer " + login(emailAdmin, SENHA);
        Long id = usuarioRepository.findByEmailIgnoreCase(emailAdmin).orElseThrow().getId();

        mockMvc.perform(put("/usuarios/" + id).header(HttpHeaders.AUTHORIZATION, bearer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("nome", "Admin", "perfil", "USUARIO", "ativo", true))))
                .andExpect(status().isUnprocessableEntity());

        usuarioRepository.findAll().stream()
                .filter(u -> u.isAdmin() && !u.getEmail().equals(emailAdmin))
                .forEach(u -> { u.setAtivo(true); usuarioRepository.save(u); });
    }

    @Test
    void excessoDeTentativasDeLoginRetorna429() throws Exception {
        String alvo = "bruteforce-" + UUID.randomUUID().toString().substring(0, 6) + "@teste.local";
        for (int i = 0; i < 5; i++) {
            mockMvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                            .content(json(Map.of("email", alvo, "senha", "x" + i))))
                    .andExpect(status().isUnauthorized());
        }
        mockMvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("email", alvo, "senha", "x"))))
                .andExpect(status().isTooManyRequests())
                .andExpect(header().exists("Retry-After"));
    }

    private void criar(String email, PerfilUsuario perfil) {
        usuarioRepository.save(Usuario.builder()
                .nome(perfil.name())
                .email(email)
                .senhaHash(passwordEncoder.encode(SENHA))
                .perfil(perfil)
                .ativo(true)
                .build());
    }

    private String login(String email, String senha) throws Exception {
        String body = mockMvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("email", email, "senha", senha))))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        JsonNode node = objectMapper.readTree(body);
        return node.get("token").asText();
    }

    private String json(Object o) throws Exception {
        return objectMapper.writeValueAsString(o);
    }
}
