package br.com.gestaoobras.api.controller;

import br.com.gestaoobras.api.support.ComUsuario;
import br.com.gestaoobras.api.domain.entity.Obra;
import br.com.gestaoobras.api.domain.enums.StatusObra;
import br.com.gestaoobras.api.repository.DocumentoObraRepository;
import br.com.gestaoobras.api.repository.LancamentoFinanceiroRepository;
import br.com.gestaoobras.api.repository.ObraRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@ComUsuario
class DocumentoObraControllerIntegrationTest {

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
                .nome("Residencial Vista Verde")
                .cliente("Construtora Beta")
                .endereco("Av. das Flores, 500")
                .responsavel("Eng. Lucas Lima")
                .orcamentoPrevisto(new BigDecimal("100000.00"))
                .dataInicio(LocalDate.now().minusDays(15))
                .previsaoFim(LocalDate.now().plusDays(90))
                .status(StatusObra.EM_ANDAMENTO)
                .progressoPercentual(30)
                .build());
    }

    @Test
    void deveImportarXmlNfeRegistrarDespesaAutomaticamenteEExportarEmPdfJpgPng() throws Exception {
        String xmlNfe = """
                <?xml version="1.0" encoding="UTF-8"?>
                <nfeProc>
                  <NFe>
                    <infNFe Id="NFe35261112345678000199550010000010421000010420">
                      <ide>
                        <nNF>1042</nNF>
                        <dhEmi>2026-11-20T10:15:00-03:00</dhEmi>
                      </ide>
                      <emit>
                        <CNPJ>12345678000199</CNPJ>
                        <xNome>ConstruMais Materiais Ltda</xNome>
                      </emit>
                      <det nItem="1">
                        <prod>
                          <xProd>Cimento CP-II 50kg</xProd>
                          <qCom>100</qCom>
                          <vProd>3850.00</vProd>
                        </prod>
                      </det>
                      <total>
                        <ICMSTot>
                          <vNF>3850.00</vNF>
                        </ICMSTot>
                      </total>
                    </infNFe>
                  </NFe>
                </nfeProc>
                """;

        MockMultipartFile file = new MockMultipartFile(
                "arquivo",
                "nfe-1042.xml",
                "application/xml",
                xmlNfe.getBytes(StandardCharsets.UTF_8)
        );

        String responseJson = mockMvc.perform(multipart("/obras/{id}/documentos/nota-fiscal", obra.getId())
                        .file(file)
                        .param("registrarLancamento", "true")
                        .param("statusPagamento", "PAGO"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.numeroDocumento", is("1042")))
                .andExpect(jsonPath("$.fornecedorNome", is("ConstruMais Materiais Ltda")))
                .andExpect(jsonPath("$.fornecedorCnpj", is("12.345.678/0001-99")))
                .andExpect(jsonPath("$.valorExtraido", is(3850.00)))
                .andExpect(jsonPath("$.lancamentoId", notNullValue()))
                .andExpect(jsonPath("$.statusProcessamento", is("PROCESSADO")))
                .andReturn()
                .getResponse()
                .getContentAsString();

        Long docId = objectMapper.readTree(responseJson).get("id").asLong();

        // Verifica desconto automático no resumo financeiro e dashboard
        mockMvc.perform(get("/obras/{id}/resumo-financeiro", obra.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalDespesasPagas", is(3850.00)))
                .andExpect(jsonPath("$.orcamentoDisponivel", is(96150.00)));

        // Reimportar mesma chave NF-e deve retornar 409 Conflict
        mockMvc.perform(multipart("/obras/{id}/documentos/nota-fiscal", obra.getId()).file(file))
                .andExpect(status().isConflict());

        // Exportar em PDF, JPG, JPEG e PNG
        byte[] pdfBytes = mockMvc.perform(get("/documentos/{id}/export", docId).param("formato", "PDF"))
                .andExpect(status().isOk())
                .andExpect(content().contentType("application/pdf"))
                .andReturn().getResponse().getContentAsByteArray();
        assertThat(pdfBytes.length).isGreaterThan(500);

        byte[] jpgBytes = mockMvc.perform(get("/documentos/{id}/export", docId).param("formato", "JPG"))
                .andExpect(status().isOk())
                .andExpect(content().contentType("image/jpeg"))
                .andReturn().getResponse().getContentAsByteArray();
        assertThat(jpgBytes.length).isGreaterThan(500);

        byte[] jpegBytes = mockMvc.perform(get("/documentos/{id}/export", docId).param("formato", "JPEG"))
                .andExpect(status().isOk())
                .andExpect(content().contentType("image/jpeg"))
                .andReturn().getResponse().getContentAsByteArray();
        assertThat(jpegBytes.length).isGreaterThan(500);

        byte[] pngBytes = mockMvc.perform(get("/documentos/{id}/export", docId).param("formato", "PNG"))
                .andExpect(status().isOk())
                .andExpect(content().contentType("image/png"))
                .andReturn().getResponse().getContentAsByteArray();
        assertThat(pngBytes.length).isGreaterThan(500);
    }

    @Test
    void deveExtrairDadosDeNotaPdfEConverterImagemPngParaPdfEZip() throws Exception {
        // 1. Cria um PDF real em memória contendo texto de nota fiscal
        byte[] pdfInput;
        try (PDDocument doc = new PDDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            PDPage page = new PDPage();
            doc.addPage(page);
            try (PDPageContentStream cs = new PDPageContentStream(doc, page)) {
                cs.beginText();
                cs.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 12);
                cs.newLineAtOffset(50, 750);
                cs.showText("NOTA FISCAL 9981");
                cs.newLineAtOffset(0, -20);
                cs.showText("FORNECEDOR: Madeireira Central SA");
                cs.newLineAtOffset(0, -20);
                cs.showText("CNPJ: 98.765.432/0001-11  DATA: 15/11/2026");
                cs.newLineAtOffset(0, -20);
                cs.showText("VALOR TOTAL DA NOTA: R$ 1.250,75");
                cs.endText();
            }
            doc.save(out);
            pdfInput = out.toByteArray();
        }

        MockMultipartFile pdfFile = new MockMultipartFile(
                "arquivo", "danfe-9981.pdf", "application/pdf", pdfInput);

        mockMvc.perform(multipart("/obras/{id}/documentos/nota-fiscal", obra.getId())
                        .file(pdfFile)
                        .param("registrarLancamento", "true"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.fornecedorCnpj", is("98.765.432/0001-11")))
                .andExpect(jsonPath("$.valorExtraido", is(1250.75)))
                .andExpect(jsonPath("$.lancamentoId", notNullValue()));

        // 2. Cria uma imagem PNG em memória e converte para PDF
        BufferedImage img = new BufferedImage(200, 100, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setColor(Color.ORANGE);
        g.fillRect(0, 0, 200, 100);
        g.dispose();
        ByteArrayOutputStream pngOut = new ByteArrayOutputStream();
        ImageIO.write(img, "png", pngOut);

        MockMultipartFile pngFile = new MockMultipartFile(
                "arquivo", "recibo-foto.png", "image/png", pngOut.toByteArray());

        String pngResp = mockMvc.perform(multipart("/obras/{id}/documentos/nota-fiscal", obra.getId())
                        .file(pngFile)
                        .param("registrarLancamento", "false"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.statusProcessamento", is("REVISAO_PENDENTE")))
                .andReturn().getResponse().getContentAsString();

        Long pngDocId = objectMapper.readTree(pngResp).get("id").asLong();

        byte[] convertedPdf = mockMvc.perform(get("/documentos/{id}/export", pngDocId).param("formato", "PDF"))
                .andExpect(status().isOk())
                .andExpect(content().contentType("application/pdf"))
                .andReturn().getResponse().getContentAsByteArray();
        assertThat(convertedPdf.length).isGreaterThan(500);

        // 3. Listagem e pacote ZIP com os 2 documentos
        mockMvc.perform(get("/obras/{id}/documentos", obra.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));

        byte[] zipBytes = mockMvc.perform(get("/obras/{id}/documentos/pacote", obra.getId()).param("formato", "PDF"))
                .andExpect(status().isOk())
                .andExpect(content().contentType("application/zip"))
                .andReturn().getResponse().getContentAsByteArray();
        assertThat(zipBytes.length).isGreaterThan(500);
    }
}
