package br.com.gestaoobras.api.service;

import br.com.gestaoobras.api.domain.enums.FormatoRelatorioCliente;
import br.com.gestaoobras.api.dto.dashboard.GastoPorCentroCustoDTO;
import br.com.gestaoobras.api.dto.obra.ObraDetalheResponseDTO;
import br.com.gestaoobras.api.dto.obra.ObraResponseDTO;
import br.com.gestaoobras.api.dto.obra.ResumoFinanceiroObraDTO;
import br.com.gestaoobras.api.dto.relatorio.RelatorioClienteObraDTO;
import br.com.gestaoobras.api.dto.relatorio.RelatorioClienteObraDTO.CategoriaClienteDTO;
import br.com.gestaoobras.api.exception.BusinessRuleException;
import br.com.gestaoobras.api.service.DocumentoExportService.ExportedFile;
import lombok.RequiredArgsConstructor;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;
import org.apache.pdfbox.rendering.ImageType;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.text.Normalizer;

@Service
@RequiredArgsConstructor
public class RelatorioClienteService {

    private final ObraService obraService;
    private final AparenciaService aparenciaService;

    @Transactional(readOnly = true)
    public RelatorioClienteObraDTO gerarDadosCliente(
            Long obraId,
            boolean ocultarValoresAbsolutos,
            boolean incluirCategorias
    ) {
        ObraDetalheResponseDTO detalhe = obraService.buscarDetalhesPorId(obraId);
        ObraResponseDTO obra = detalhe.obra();
        ResumoFinanceiroObraDTO fin = detalhe.resumoFinanceiro();

        BigDecimal totalExecutado = fin.totalDespesasPagas().add(fin.totalDespesasPendentes());

        List<CategoriaClienteDTO> categorias = List.of();
        if (incluirCategorias && fin.despesasPorCentroCusto() != null) {
            categorias = fin.despesasPorCentroCusto().stream()
                    .map(item -> toCategoriaCliente(item, totalExecutado, ocultarValoresAbsolutos))
                    .toList();
        }

        return new RelatorioClienteObraDTO(
                obra.id(),
                obra.nome(),
                obra.cliente(),
                obra.endereco(),
                obra.responsavel(),
                obra.status(),
                obra.progressoPercentual(),
                obra.dataInicio(),
                obra.previsaoFim(),
                obra.dataConclusao(),
                detalhe.diasRestantes(),
                ocultarValoresAbsolutos,
                ocultarValoresAbsolutos ? null : fin.orcamentoPrevisto(),
                ocultarValoresAbsolutos ? null : totalExecutado,
                ocultarValoresAbsolutos ? null : fin.orcamentoDisponivel(),
                fin.percentualOrcamentoUtilizado(),
                categorias,
                LocalDate.now()
        );
    }

    @Transactional(readOnly = true)
    public ExportedFile exportarRelatorio(
            Long obraId,
            FormatoRelatorioCliente formato,
            boolean ocultarValoresAbsolutos,
            boolean incluirCategorias
    ) {
        RelatorioClienteObraDTO dados = gerarDadosCliente(obraId, ocultarValoresAbsolutos, incluirCategorias);
        FormatoRelatorioCliente target = formato != null ? formato : FormatoRelatorioCliente.PDF;
        String slug = slugify(dados.nomeObra());

        try {
            if (target == FormatoRelatorioCliente.CSV) {
                byte[] csv = gerarCsv(dados);
                return new ExportedFile(csv, "text/csv; charset=UTF-8", "relatorio-cliente-" + slug + ".csv");
            }

            byte[] pdfBytes = gerarPdfExecutivo(dados);
            if (target == FormatoRelatorioCliente.PDF) {
                return new ExportedFile(pdfBytes, "application/pdf", "relatorio-cliente-" + slug + ".pdf");
            }

            // JPG ou PNG em alta resolução (pronto para envio no WhatsApp)
            String imgFmt = target == FormatoRelatorioCliente.PNG ? "png" : "jpg";
            String mime = target == FormatoRelatorioCliente.PNG ? "image/png" : "image/jpeg";
            try (PDDocument pdf = Loader.loadPDF(pdfBytes);
                 ByteArrayOutputStream imgOut = new ByteArrayOutputStream()) {
                BufferedImage rendered = new PDFRenderer(pdf).renderImageWithDPI(0, 150, ImageType.RGB);
                ImageIO.write(rendered, imgFmt, imgOut);
                return new ExportedFile(
                        imgOut.toByteArray(),
                        mime,
                        "relatorio-cliente-" + slug + "." + imgFmt
                );
            }
        } catch (IOException ex) {
            throw new BusinessRuleException("Falha ao exportar relatório do cliente: " + ex.getMessage());
        }
    }

    private CategoriaClienteDTO toCategoriaCliente(
            GastoPorCentroCustoDTO item,
            BigDecimal totalExecutado,
            boolean ocultarValores
    ) {
        BigDecimal pct = BigDecimal.ZERO;
        if (totalExecutado.compareTo(BigDecimal.ZERO) > 0) {
            pct = item.totalValor()
                    .multiply(BigDecimal.valueOf(100))
                    .divide(totalExecutado, 2, RoundingMode.HALF_UP);
        }
        return new CategoriaClienteDTO(
                item.centroCustoNome(),
                pct,
                ocultarValores ? null : item.totalValor()
        );
    }

    private byte[] gerarCsv(RelatorioClienteObraDTO d) {
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd/MM/yyyy");
        StringBuilder sb = new StringBuilder();
        sb.append('\uFEFF'); // BOM UTF-8 para Excel
        sb.append("Relatorio Executivo da Obra (Modo Cliente)\n");
        sb.append("Obra;").append(csvEscape(d.nomeObra())).append('\n');
        sb.append("Cliente;").append(csvEscape(d.cliente() != null ? d.cliente() : "-")).append('\n');
        sb.append("Responsavel Tecnico;").append(csvEscape(d.responsavelTecnico())).append('\n');
        sb.append("Status;").append(d.status()).append('\n');
        sb.append("Progresso Fisico (%);").append(d.progressoPercentual()).append("%\n");
        sb.append("Data Inicio;").append(d.dataInicio().format(fmt)).append('\n');
        sb.append("Previsao Termino;").append(d.previsaoFim().format(fmt)).append('\n');
        sb.append("Execucao Orcamentaria (%);").append(d.percentualOrcamentoExecutado()).append("%\n");

        if (!d.valoresAbsolutosOcultos()) {
            sb.append("Orcamento Previsto (R$);").append(d.orcamentoPrevisto()).append('\n');
            sb.append("Total Executado (R$);").append(d.totalExecutado()).append('\n');
            sb.append("Saldo Disponivel (R$);").append(d.saldoOrcamento()).append('\n');
        }

        if (d.distribuicaoPorCategoria() != null && !d.distribuicaoPorCategoria().isEmpty()) {
            sb.append("\nDistribuicao Financeira por Categoria\n");
            if (d.valoresAbsolutosOcultos()) {
                sb.append("Categoria;Participacao (%)\n");
                for (CategoriaClienteDTO cat : d.distribuicaoPorCategoria()) {
                    sb.append(csvEscape(cat.categoria())).append(';').append(cat.percentualDoGasto()).append("%\n");
                }
            } else {
                sb.append("Categoria;Participacao (%);Valor Executado (R$)\n");
                for (CategoriaClienteDTO cat : d.distribuicaoPorCategoria()) {
                    sb.append(csvEscape(cat.categoria())).append(';')
                            .append(cat.percentualDoGasto()).append("%;")
                            .append(cat.valorExecutado()).append('\n');
                }
            }
        }

        return sb.toString().getBytes(StandardCharsets.UTF_8);
    }

    private byte[] gerarPdfExecutivo(RelatorioClienteObraDTO d) throws IOException {
        try (PDDocument document = new PDDocument();
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            PDPage page = new PDPage(PDRectangle.A4);
            document.addPage(page);

            float width = page.getMediaBox().getWidth();
            float height = page.getMediaBox().getHeight();
            float margin = 42f;
            float contentW = width - (margin * 2);

            PDType1Font bold = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
            PDType1Font regular = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
            NumberFormat brl = NumberFormat.getCurrencyInstance(Locale.of("pt", "BR"));
            DateTimeFormatter dateFmt = DateTimeFormatter.ofPattern("dd/MM/yyyy");

            var aparencia = aparenciaService.obter();
            Color marca = Color.decode(aparencia.corPrimaria());
            String nomeEmpresa = aparencia.nomeEmpresa();
            AparenciaService.Logo logo = aparencia.possuiLogo() ? aparenciaService.carregarLogoOpcional() : null;

            try (PDPageContentStream cs = new PDPageContentStream(document, page)) {
                // Banner topo
                cs.setNonStrokingColor(new Color(15, 23, 42));
                cs.addRect(margin, height - 125, contentW, 85);
                cs.fill();
                // Faixa lateral na cor da marca
                cs.setNonStrokingColor(marca);
                cs.addRect(margin, height - 125, 6, 85);
                cs.fill();

                if (logo != null) {
                    try {
                        PDImageXObject img = PDImageXObject.createFromByteArray(document, logo.conteudo(), "logo");
                        float maxH = 52f;
                        float maxW = 120f;
                        float escala = Math.min(maxW / img.getWidth(), maxH / img.getHeight());
                        float w = img.getWidth() * escala;
                        float h = img.getHeight() * escala;
                        cs.drawImage(img, margin + contentW - w - 16, height - 82 - h / 2, w, h);
                    } catch (IOException | IllegalArgumentException ex) {
                        // formato não suportado pelo PDFBox (ex.: WEBP): segue sem logo
                    }
                }

                cs.setNonStrokingColor(clarear(marca));
                drawText(cs, bold, 9, margin + 18, height - 62,
                        truncar(paraPdf(nomeEmpresa).toUpperCase() + "  |  RELATORIO EXECUTIVO (VISAO CLIENTE)", 70));
                cs.setNonStrokingColor(Color.WHITE);
                drawText(cs, bold, 16, margin + 18, height - 86, truncar(d.nomeObra(), 55));
                cs.setNonStrokingColor(new Color(203, 213, 225));
                String sub = "Cliente: " + (d.cliente() != null ? d.cliente() : "Nao informado")
                        + "  |  Emitido em: " + d.dataGeracao().format(dateFmt);
                drawText(cs, regular, 9.5f, margin + 18, height - 108, truncar(sub, 85));

                float y = height - 152;
                cs.setNonStrokingColor(new Color(30, 41, 59));

                // Dados Gerais & Cronograma
                drawText(cs, bold, 11.5f, margin, y, "1. Cronograma e Progresso Fisico");
                y -= 18;
                drawText(cs, regular, 10, margin, y, "Endereco: " + truncar(d.endereco(), 80));
                y -= 16;
                drawText(cs, regular, 10, margin, y,
                        "Responsavel Tecnico: " + d.responsavelTecnico() + "   |   Status: " + d.status());
                y -= 16;
                String prazoTexto = d.dataConclusao() != null
                        ? "Concluida em " + d.dataConclusao().format(dateFmt)
                        : (d.diasRestantes() >= 0
                        ? d.diasRestantes() + " dias restantes"
                        : Math.abs(d.diasRestantes()) + " dias alem da previsao");
                drawText(cs, regular, 10, margin, y,
                        "Inicio: " + d.dataInicio().format(dateFmt)
                                + "   |   Previsao Termino: " + d.previsaoFim().format(dateFmt)
                                + "   |   " + prazoTexto);

                // Barra de progresso fisico
                y -= 24;
                drawText(cs, bold, 10, margin, y, "Progresso Fisico Atual: " + d.progressoPercentual() + "%");
                y -= 14;
                drawProgressBar(cs, margin, y, contentW, 10, d.progressoPercentual(), marca);

                // Secao Financeira
                y -= 34;
                cs.setNonStrokingColor(new Color(30, 41, 59));
                drawText(cs, bold, 11.5f, margin, y, "2. Resumo Financeiro da Obra");
                y -= 20;

                if (d.valoresAbsolutosOcultos()) {
                    drawText(cs, regular, 10, margin, y,
                            "Modo resumido ativo: valores monetarios absolutos ocultados a pedido.");
                    y -= 18;
                } else {
                    drawText(cs, regular, 10, margin, y,
                            "Orcamento Previsto: " + brl.format(d.orcamentoPrevisto())
                                    + "   |   Total Executado: " + brl.format(d.totalExecutado()));
                    y -= 16;
                    drawText(cs, regular, 10, margin, y,
                            "Saldo Disponivel no Orcamento: " + brl.format(d.saldoOrcamento()));
                    y -= 18;
                }

                drawText(cs, bold, 10, margin, y,
                        "Execucao Orcamentaria: " + d.percentualOrcamentoExecutado() + "%");
                y -= 14;
                Color barColor = d.percentualOrcamentoExecutado().compareTo(BigDecimal.valueOf(100)) > 0
                        ? new Color(225, 29, 72)
                        : new Color(16, 185, 129);
                drawProgressBar(cs, margin, y, contentW, 10, d.percentualOrcamentoExecutado().doubleValue(), barColor);

                // Distribuicao por categoria
                if (d.distribuicaoPorCategoria() != null && !d.distribuicaoPorCategoria().isEmpty()) {
                    y -= 34;
                    cs.setNonStrokingColor(new Color(30, 41, 59));
                    drawText(cs, bold, 11.5f, margin, y, "3. Distribuicao por Categoria (Resumo Agregado)");
                    y -= 20;

                    for (CategoriaClienteDTO cat : d.distribuicaoPorCategoria()) {
                        if (y < 80) break;
                        String linha = d.valoresAbsolutosOcultos()
                                ? String.format("- %s: %s%%", cat.categoria(), cat.percentualDoGasto())
                                : String.format("- %s: %s%% (%s)",
                                cat.categoria(), cat.percentualDoGasto(), brl.format(cat.valorExecutado()));
                        drawText(cs, regular, 9.8f, margin + 6, y, truncar(linha, 88));
                        y -= 16;
                    }
                }

                // Rodape
                cs.setNonStrokingColor(new Color(100, 116, 139));
                drawText(cs, regular, 8, margin, 42,
                        "Documento gerado automaticamente pelo Sistema Gestao de Obras - informacoes internas e dados sensiveis omitidos.");
            }

            document.save(out);
            return out.toByteArray();
        }
    }

    private void drawProgressBar(
            PDPageContentStream cs,
            float x,
            float y,
            float width,
            float height,
            double percent,
            Color fillColor
    ) throws IOException {
        double clamped = Math.max(0, Math.min(100, percent));
        cs.setNonStrokingColor(new Color(226, 232, 240));
        cs.addRect(x, y, width, height);
        cs.fill();

        cs.setNonStrokingColor(fillColor);
        cs.addRect(x, y, (float) (width * (clamped / 100.0)), height);
        cs.fill();
    }

    private void drawText(
            PDPageContentStream cs,
            PDType1Font font,
            float size,
            float x,
            float y,
            String text
    ) throws IOException {
        cs.beginText();
        cs.setFont(font, size);
        cs.newLineAtOffset(x, y);
        cs.showText(sanitize(text));
        cs.endText();
    }

    private String sanitize(String value) {
        if (value == null) return "";
        return value.replace('\n', ' ').replace('\r', ' ').replaceAll("[^\\x20-\\x7E\\xA0-\\xFF]", "");
    }

    private String truncar(String value, int max) {
        if (value == null) return "";
        return value.length() > max ? value.substring(0, max - 3) + "..." : value;
    }

    private String csvEscape(String value) {
        if (value == null) return "";
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }

    private String slugify(String text) {
        if (text == null) return "obra";
        return text.toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("(^-|-$)", "");
    }

    /** Fontes Standard 14 só cobrem WinAnsi: remove acentos e caracteres fora do ASCII imprimível. */
    private static String paraPdf(String texto) {
        if (texto == null) {
            return "";
        }
        return Normalizer.normalize(texto, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .replaceAll("[^\\x20-\\x7E]", "");
    }

    private static Color clarear(Color c) {
        return new Color(
                (c.getRed() + 255 * 2) / 3,
                (c.getGreen() + 255 * 2) / 3,
                (c.getBlue() + 255 * 2) / 3);
    }
}
