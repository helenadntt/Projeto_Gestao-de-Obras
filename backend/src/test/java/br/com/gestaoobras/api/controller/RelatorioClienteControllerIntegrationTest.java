package br.com.gestaoobras.api.controller;

import br.com.gestaoobras.api.support.ComUsuario;
import br.com.gestaoobras.api.domain.entity.CentroCusto;
import br.com.gestaoobras.api.domain.entity.LancamentoFinanceiro;
import br.com.gestaoobras.api.domain.entity.Obra;
import br.com.gestaoobras.api.domain.enums.StatusObra;
import br.com.gestaoobras.api.domain.enums.StatusPagamento;
import br.com.gestaoobras.api.domain.enums.TipoLancamento;
import br.com.gestaoobras.api.repository.CentroCustoRepository;
import br.com.gestaoobras.api.repository.DocumentoObraRepository;
import br.com.gestaoobras.api.repository.LancamentoFinanceiroRepository;
import br.com.gestaoobras.api.repository.ObraRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@ComUsuario
class RelatorioClienteControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private DocumentoObraRepository documentoRepository;

    @Autowired
    private LancamentoFinanceiroRepository lancamentoRepository;

    @Autowired
    private ObraRepository obraRepository;

    @Autowired
    private CentroCustoRepository centroCustoRepository;

    private Obra obra;

    @BeforeEach
    void setup() {
        documentoRepository.deleteAll();
        lancamentoRepository.deleteAll();
        obraRepository.deleteAll();

        obra = obraRepository.save(Obra.builder()
                .nome("Edificio Aurora")
                .cliente("Familia Andrade")
                .endereco("Av. Beira Mar, 800")
                .responsavel("Eng. Mariana Oliveira")
                .orcamentoPrevisto(new BigDecimal("100000.00"))
                .dataInicio(LocalDate.now().minusDays(30))
                .previsaoFim(LocalDate.now().plusDays(90))
                .status(StatusObra.EM_ANDAMENTO)
                .progressoPercentual(45)
                .build());

        CentroCusto cc = centroCustoRepository.findAllByAtivoTrueOrderByNomeAsc().getFirst();

        lancamentoRepository.save(LancamentoFinanceiro.builder()
                .obra(obra)
                .centroCusto(cc)
                .descricao("Compra interna cimento - fornecedor sigiloso XYZ")
                .tipo(TipoLancamento.DESPESA)
                .valor(new BigDecimal("25000.00"))
                .dataCompetencia(LocalDate.now().minusDays(5))
                .dataPagamento(LocalDate.now().minusDays(4))
                .statusPagamento(StatusPagamento.PAGO)
                .observacoes("MARGEM_INTERNA_SECRETA_30_POR_CENTO")
                .build());

        lancamentoRepository.save(LancamentoFinanceiro.builder()
                .obra(obra)
                .centroCusto(cc)
                .descricao("Lancamento cancelado nao deve aparecer")
                .tipo(TipoLancamento.DESPESA)
                .valor(new BigDecimal("99999.00"))
                .dataCompetencia(LocalDate.now().minusDays(2))
                .statusPagamento(StatusPagamento.CANCELADO)
                .build());
    }

    @Test
    void deveGerarRelatorioSanitizadoSemDadosSensiveisEExportarEmPdfJpgPngCsv() throws Exception {
        // 1. JSON padrão (com valores agregados, mas SEM observações internas nem cancelados)
        String json = mockMvc.perform(get("/obras/{id}/relatorio-cliente", obra.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nomeObra", is("Edificio Aurora")))
                .andExpect(jsonPath("$.progressoPercentual", is(45)))
                .andExpect(jsonPath("$.totalExecutado", is(25000.00)))
                .andExpect(jsonPath("$.percentualOrcamentoExecutado", is(25.00)))
                .andExpect(jsonPath("$.distribuicaoPorCategoria", hasSize(1)))
                .andReturn().getResponse().getContentAsString();

        assertThat(json).doesNotContain("MARGEM_INTERNA_SECRETA");
        assertThat(json).doesNotContain("fornecedor sigiloso");
        assertThat(json).doesNotContain("99999");

        // 2. Modo ocultar valores absolutos
        mockMvc.perform(get("/obras/{id}/relatorio-cliente", obra.getId())
                        .param("ocultarValoresAbsolutos", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valoresAbsolutosOcultos", is(true)))
                .andExpect(jsonPath("$.orcamentoPrevisto").doesNotExist())
                .andExpect(jsonPath("$.percentualOrcamentoExecutado", is(25.00)));

        // 3. Exportações PDF, JPG, PNG e CSV
        byte[] pdf = mockMvc.perform(get("/obras/{id}/relatorio-cliente/export", obra.getId()).param("formato", "PDF"))
                .andExpect(status().isOk())
                .andExpect(content().contentType("application/pdf"))
                .andReturn().getResponse().getContentAsByteArray();
        assertThat(pdf.length).isGreaterThan(500);

        byte[] jpg = mockMvc.perform(get("/obras/{id}/relatorio-cliente/export", obra.getId()).param("formato", "JPG"))
                .andExpect(status().isOk())
                .andExpect(content().contentType("image/jpeg"))
                .andReturn().getResponse().getContentAsByteArray();
        assertThat(jpg.length).isGreaterThan(500);

        byte[] png = mockMvc.perform(get("/obras/{id}/relatorio-cliente/export", obra.getId()).param("formato", "PNG"))
                .andExpect(status().isOk())
                .andExpect(content().contentType("image/png"))
                .andReturn().getResponse().getContentAsByteArray();
        assertThat(png.length).isGreaterThan(500);

        byte[] csvBytes = mockMvc.perform(get("/obras/{id}/relatorio-cliente/export", obra.getId())
                        .param("formato", "CSV")
                        .param("ocultarValoresAbsolutos", "true"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsByteArray();
        String csvText = new String(csvBytes, StandardCharsets.UTF_8);
        assertThat(csvText).contains("Edificio Aurora");
        assertThat(csvText).doesNotContain("MARGEM_INTERNA_SECRETA");
        assertThat(csvText).doesNotContain("25000");
    }
}
