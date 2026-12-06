package br.com.gestaoobras.api.controller;

import br.com.gestaoobras.api.support.ComUsuario;
import br.com.gestaoobras.api.domain.entity.Obra;
import br.com.gestaoobras.api.domain.enums.StatusObra;
import br.com.gestaoobras.api.dto.voz.ComandoVozRequestDTO;
import br.com.gestaoobras.api.repository.DocumentoObraRepository;
import br.com.gestaoobras.api.repository.LancamentoFinanceiroRepository;
import br.com.gestaoobras.api.repository.ObraRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@ComUsuario
class VozControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private DocumentoObraRepository documentoRepository;

    @Autowired
    private LancamentoFinanceiroRepository lancamentoRepository;

    @Autowired
    private ObraRepository obraRepository;

    private Obra obra;

    @BeforeEach
    void setup() {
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
    void deveInterpretarERegistrarDespesaPorComandoDeVoz() throws Exception {
        ComandoVozRequestDTO req = new ComandoVozRequestDTO(
                "Registrar despesa de R$ 1.850,00 de cimento na obra Residencial Solar pago hoje",
                null,
                true
        );

        mockMvc.perform(post("/voz/interpretar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.acao", is("CRIAR_LANCAMENTO")))
                .andExpect(jsonPath("$.obraId", is(obra.getId().intValue())))
                .andExpect(jsonPath("$.tipoLancamento", is("DESPESA")))
                .andExpect(jsonPath("$.valor", is(1850.00)))
                .andExpect(jsonPath("$.statusPagamento", is("PAGO")))
                .andExpect(jsonPath("$.executado", is(true)))
                .andExpect(jsonPath("$.registroCriadoId", notNullValue()));

        mockMvc.perform(get("/obras/{id}/resumo-financeiro", obra.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalDespesasPagas", is(1850.00)));
    }

    @Test
    void deveInterpretarEAtualizarProgressoPorComandoDeVoz() throws Exception {
        ComandoVozRequestDTO req = new ComandoVozRequestDTO(
                "Atualizar progresso da obra Residencial Solar para 85 por cento",
                null,
                true
        );

        mockMvc.perform(post("/voz/interpretar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.acao", is("ATUALIZAR_PROGRESSO_OBRA")))
                .andExpect(jsonPath("$.progressoPercentual", is(85)))
                .andExpect(jsonPath("$.executado", is(true)));

        mockMvc.perform(get("/obras/{id}", obra.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.obra.progressoPercentual", is(85)));
    }
}
