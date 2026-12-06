package br.com.gestaoobras.api.controller;

import br.com.gestaoobras.api.ai.AiChatProvider;
import br.com.gestaoobras.api.ai.AiFerramenta;
import br.com.gestaoobras.api.domain.entity.Obra;
import br.com.gestaoobras.api.domain.enums.PerfilUsuario;
import br.com.gestaoobras.api.domain.enums.StatusObra;
import br.com.gestaoobras.api.repository.DocumentoObraRepository;
import br.com.gestaoobras.api.repository.LancamentoFinanceiroRepository;
import br.com.gestaoobras.api.repository.ObraRepository;
import br.com.gestaoobras.api.support.ComUsuario;
import br.com.gestaoobras.api.support.RoteiroAiProvider;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.empty;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@ComUsuario(perfil = PerfilUsuario.USUARIO)
class ChatControllerIntegrationTest {

    @TestConfiguration
    static class ProvedorDeTeste {
        @Bean
        @Primary
        RoteiroAiProvider roteiroAiProvider() {
            return new RoteiroAiProvider();
        }
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private RoteiroAiProvider ia;

    @Autowired
    private AiChatProvider provedorInjetado;

    @Autowired
    private ObraRepository obraRepository;

    @Autowired
    private LancamentoFinanceiroRepository lancamentoRepository;

    @Autowired
    private DocumentoObraRepository documentoRepository;

    private Obra obra;

    @BeforeEach
    void setup() {
        ia.reiniciar();
        documentoRepository.deleteAll();
        lancamentoRepository.deleteAll();
        obraRepository.deleteAll();
        obra = obraRepository.save(Obra.builder()
                .nome("Residencial Solar")
                .cliente("Grupo Horizonte")
                .endereco("Rua A, 120")
                .responsavel("Eng. Ana")
                .orcamentoPrevisto(new BigDecimal("200000.00"))
                .dataInicio(LocalDate.now().minusDays(20))
                .previsaoFim(LocalDate.now().plusDays(60))
                .status(StatusObra.EM_ANDAMENTO)
                .progressoPercentual(30)
                .build());
    }

    @Test
    void usaOProvedorDeTesteNoLugarDoGemini() {
        assertThat(provedorInjetado).isSameAs(ia);
    }

    @Test
    void semIaRespondeComDocumentacaoSemInventar() throws Exception {
        ia.disponivel = false;
        enviar(null, "como importar uma nota fiscal?")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.iaDisponivel", is(false)))
                .andExpect(jsonPath("$.mensagem.conteudo", containsString("não está configurado")))
                .andExpect(jsonPath("$.mensagem.fontes", not(empty())));
    }

    @Test
    void consultaDadosComFerramentaERespondeComTextoDoModelo() throws Exception {
        ia.chamar("listar_obras", Map.of("busca", "Solar"))
                .responder("Você tem 1 obra: **Residencial Solar**, 30% concluída.");

        enviar(null, "quais obras eu tenho?")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.iaDisponivel", is(true)))
                .andExpect(jsonPath("$.mensagem.conteudo", containsString("Residencial Solar")));

        String resultado = objectMapper.writeValueAsString(ia.resultadosRecebidos.getFirst().getFirst().resultado());
        assertThat(resultado).contains("Residencial Solar").contains("\"id\":" + obra.getId());
        assertThat(ia.ultimasInstrucoes).contains("Página atual: /obras");
    }

    @Test
    void acaoDeEscritaSoExecutaAposConfirmacaoEUmaUnicaVez() throws Exception {
        ia.chamar("criar_lancamento", Map.of(
                        "obraId", obra.getId(), "tipo", "DESPESA", "descricao", "Cimento CP-II",
                        "valor", 1850.00, "statusPagamento", "PAGO"))
                .responder("Preparei o lançamento. Confira e confirme.");

        JsonNode resposta = json(enviar(null, "lança 1850 de cimento pago hoje na Residencial Solar")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mensagem.acoes", hasSize(1)))
                .andExpect(jsonPath("$.mensagem.acoes[0].status", is("PENDENTE")))
                .andExpect(jsonPath("$.mensagem.acoes[0].resumo", containsString("R$")))
                .andReturn().getResponse().getContentAsString());

        assertThat(lancamentoRepository.count()).as("nada é gravado antes da confirmação").isZero();
        long acaoId = resposta.at("/mensagem/acoes/0/id").asLong();

        mockMvc.perform(post("/chat/acoes/" + acaoId + "/confirmar"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mensagem.conteudo", containsString("criado")))
                .andExpect(jsonPath("$.mensagem.acoes[0].status", is("EXECUTADA")));
        assertThat(lancamentoRepository.count()).isEqualTo(1);

        mockMvc.perform(post("/chat/acoes/" + acaoId + "/confirmar"))
                .andExpect(status().isConflict());
        assertThat(lancamentoRepository.count()).as("duplo clique não duplica").isEqualTo(1);
    }

    @Test
    void acaoCanceladaNaoPodeSerConfirmada() throws Exception {
        ia.chamar("atualizar_progresso_obra", Map.of("obraId", obra.getId(), "progressoPercentual", 55))
                .responder("Confirme a atualização.");
        long acaoId = json(enviar(null, "a obra está com 55%").andReturn().getResponse().getContentAsString())
                .at("/mensagem/acoes/0/id").asLong();

        mockMvc.perform(post("/chat/acoes/" + acaoId + "/cancelar"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("CANCELADA")));
        mockMvc.perform(post("/chat/acoes/" + acaoId + "/confirmar"))
                .andExpect(status().isConflict());
        assertThat(obraRepository.findById(obra.getId()).orElseThrow().getProgressoPercentual()).isEqualTo(30);
    }

    @Test
    void argumentosInvalidosVoltamAoModeloSemCriarAcao() throws Exception {
        ia.chamar("criar_lancamento", Map.of("obraId", obra.getId(), "tipo", "DESPESA", "descricao", "x", "valor", -5))
                .responder("O valor precisa ser maior que zero. Qual o valor correto?");

        enviar(null, "lança uma despesa negativa")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mensagem.acoes", hasSize(0)));
        String retorno = objectMapper.writeValueAsString(ia.resultadosRecebidos.getFirst().getFirst().resultado());
        assertThat(retorno).contains("erro").contains("maior que zero");
    }

    @Test
    void usuarioComumNaoRecebeNemExecutaFerramentaDeAdmin() throws Exception {
        ia.chamar("listar_usuarios", Map.of()).responder("Não tenho acesso a isso.");

        enviar(null, "liste os usuários").andExpect(status().isOk());

        assertThat(ia.ultimasFerramentasDeclaradas).extracting(AiFerramenta::nome)
                .contains("listar_obras", "criar_lancamento")
                .doesNotContain("listar_usuarios");
        String retorno = objectMapper.writeValueAsString(ia.resultadosRecebidos.getFirst().getFirst().resultado());
        assertThat(retorno).contains("Ferramenta indisponível");
    }

    @Test
    @ComUsuario(perfil = PerfilUsuario.ADMIN)
    void adminRecebeFerramentasAdministrativas() throws Exception {
        ia.responder("Olá!");
        enviar(null, "oi").andExpect(status().isOk());
        assertThat(ia.ultimasFerramentasDeclaradas).extracting(AiFerramenta::nome).contains("listar_usuarios");
    }

    @Test
    void navegacaoGeraBotaoComRotaInterna() throws Exception {
        ia.chamar("navegar_para", Map.of("destino", "OBRA", "obraId", obra.getId()))
                .responder("Abri o atalho para a obra.");
        enviar(null, "me leva para a obra")
                .andExpect(jsonPath("$.mensagem.acoesCliente[0].rota", is("/obras/" + obra.getId())));
    }

    @Test
    void historicoPersisteELimparConversaApaga() throws Exception {
        ia.responder("Primeira resposta.");
        long conversaId = json(enviar(null, "primeira pergunta").andReturn().getResponse().getContentAsString())
                .get("conversaId").asLong();
        ia.responder("Segunda resposta.");
        enviar(conversaId, "segunda pergunta").andExpect(status().isOk());

        mockMvc.perform(get("/chat/conversas/atual"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is((int) conversaId)))
                .andExpect(jsonPath("$.mensagens", hasSize(4)));

        mockMvc.perform(delete("/chat/conversas/" + conversaId)).andExpect(status().isNoContent());
        mockMvc.perform(get("/chat/conversas/atual")).andExpect(status().isNoContent());
    }

    @Test
    void naoAcessaConversaOuAcaoDeOutroUsuario() throws Exception {
        ia.chamar("atualizar_progresso_obra", Map.of("obraId", obra.getId(), "progressoPercentual", 80)).responder("ok");
        JsonNode r = json(enviar(null, "80%").andReturn().getResponse().getContentAsString());
        long acaoId = r.at("/mensagem/acoes/0/id").asLong();
        long conversaId = r.get("conversaId").asLong();

        // Mesmo endpoint, outro usuário autenticado.
        mockMvc.perform(post("/chat/acoes/" + acaoId + "/confirmar")
                        .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors
                                .securityContext(outroUsuario())))
                .andExpect(status().isNotFound());
        mockMvc.perform(post("/chat/mensagens")
                        .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors
                                .securityContext(outroUsuario()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("conversaId", conversaId, "mensagem", "oi"))))
                .andExpect(status().isNotFound());
    }

    @Test
    void mensagemVaziaRetorna400() throws Exception {
        mockMvc.perform(post("/chat/mensagens").contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("mensagem", "  "))))
                .andExpect(status().isBadRequest());
    }

    @Autowired
    private br.com.gestaoobras.api.repository.UsuarioRepository usuarioRepository;

    private org.springframework.security.core.context.SecurityContext outroUsuario() {
        var u = usuarioRepository.findByEmailIgnoreCase("outro-chat@teste.local").orElseGet(() ->
                usuarioRepository.save(br.com.gestaoobras.api.domain.entity.Usuario.builder()
                        .nome("Outro").email("outro-chat@teste.local").senhaHash("x".repeat(60))
                        .perfil(PerfilUsuario.USUARIO).ativo(true).build()));
        var ctx = org.springframework.security.core.context.SecurityContextHolder.createEmptyContext();
        ctx.setAuthentication(new br.com.gestaoobras.api.security.UsuarioAuthenticationToken(
                br.com.gestaoobras.api.security.UsuarioAutenticado.de(u), null));
        return ctx;
    }

    private org.springframework.test.web.servlet.ResultActions enviar(Long conversaId, String mensagem) throws Exception {
        Map<String, Object> body = new java.util.HashMap<>();
        body.put("mensagem", mensagem);
        body.put("paginaAtual", "/obras");
        if (conversaId != null) {
            body.put("conversaId", conversaId);
        }
        return mockMvc.perform(post("/chat/mensagens").contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)));
    }

    private JsonNode json(String s) throws Exception {
        return objectMapper.readTree(s);
    }
}
