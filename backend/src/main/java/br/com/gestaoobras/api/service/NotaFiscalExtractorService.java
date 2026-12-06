package br.com.gestaoobras.api.service;

import br.com.gestaoobras.api.ai.gemini.GeminiClient;
import br.com.gestaoobras.api.dto.documento.DadosNotaFiscalExtraidos;
import br.com.gestaoobras.api.dto.documento.DadosNotaFiscalExtraidos.ItemNotaDTO;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Service;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.ByteArrayInputStream;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotaFiscalExtractorService {

    private static final Pattern CHAVE_NFE_PATTERN = Pattern.compile("\\b(\\d{44})\\b");
    private static final Pattern CNPJ_PATTERN = Pattern.compile("\\b(\\d{2}\\.\\d{3}\\.\\d{3}/\\d{4}-\\d{2})\\b");
    private static final Pattern NUMERO_NF_PATTERN = Pattern.compile(
            "(?:NF-?e|NOTA\\s+FISCAL|N[º°o.]?)\\s*[:#-]?\\s*0*(\\d{3,12})",
            Pattern.CASE_INSENSITIVE
    );
    private static final Pattern VALOR_TOTAL_PATTERN = Pattern.compile(
            "(?:VALOR\\s+TOTAL(?:\\s+DA\\s+NOTA)?|TOTAL\\s+A\\s+PAGAR|TOTAL\\s+GERAL|VALOR\\s+L[IÍ]QUIDO)[^0-9]{0,25}(?:R\\$\\s*)?([0-9]{1,3}(?:\\.[0-9]{3})*,[0-9]{2}|[0-9]+\\.[0-9]{2})",
            Pattern.CASE_INSENSITIVE
    );
    private static final Pattern MOEDA_BRL_PATTERN = Pattern.compile(
            "R\\$\\s*([0-9]{1,3}(?:\\.[0-9]{3})*,[0-9]{2})"
    );
    private static final Pattern DATA_BR_PATTERN = Pattern.compile("\\b(\\d{2}/\\d{2}/\\d{4})\\b");
    private static final Pattern FORNECEDOR_PATTERN = Pattern.compile(
            "(?:RAZ[AÃ]O\\s+SOCIAL|EMITENTE|FORNECEDOR)\\s*[:\\-]\\s*([^\\r\\n]{3,120})",
            Pattern.CASE_INSENSITIVE
    );

    private final ObjectMapper objectMapper;
    private final GeminiClient geminiClient;



    public DadosNotaFiscalExtraidos extrair(String filename, String mimeType, byte[] content) {
        String lowerName = filename != null ? filename.toLowerCase(Locale.ROOT) : "";
        String lowerMime = mimeType != null ? mimeType.toLowerCase(Locale.ROOT) : "";

        if (lowerName.endsWith(".xml") || lowerMime.contains("xml")) {
            return extrairDeXml(content);
        }

        if (lowerName.endsWith(".pdf") || lowerMime.contains("pdf")) {
            DadosNotaFiscalExtraidos dePdf = extrairDePdfTexto(content);
            if (dePdf.valorTotal() != null) {
                return dePdf;
            }
            if (isGeminiHabilitado()) {
                DadosNotaFiscalExtraidos deGemini = tentarExtrairComGemini("application/pdf", content);
                if (deGemini != null) {
                    return deGemini;
                }
            }
            return dePdf;
        }

        if (lowerMime.startsWith("image/")
                || lowerName.endsWith(".jpg")
                || lowerName.endsWith(".jpeg")
                || lowerName.endsWith(".png")) {
            if (isGeminiHabilitado()) {
                String safeMime = lowerName.endsWith(".png") ? "image/png" : "image/jpeg";
                DadosNotaFiscalExtraidos deGemini = tentarExtrairComGemini(safeMime, content);
                if (deGemini != null) {
                    return deGemini;
                }
            }
            return new DadosNotaFiscalExtraidos(
                    null, null, null, null, null, null,
                    "Nota fiscal " + (filename != null ? filename : "enviada"),
                    null,
                    "IMAGEM_REVISAO_MANUAL",
                    List.of()
            );
        }

        return new DadosNotaFiscalExtraidos(
                null, null, null, null, null, null,
                filename, null, "REVISAO_MANUAL", List.of()
        );
    }

    private DadosNotaFiscalExtraidos extrairDeXml(byte[] content) {
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setNamespaceAware(false);
            factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
            factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);

            DocumentBuilder builder = factory.newDocumentBuilder();
            Document doc = builder.parse(new ByteArrayInputStream(content));
            doc.getDocumentElement().normalize();

            String chave = null;
            NodeList infNFeList = doc.getElementsByTagName("infNFe");
            if (infNFeList.getLength() > 0 && infNFeList.item(0) instanceof Element infNFe) {
                String idAttr = infNFe.getAttribute("Id");
                if (idAttr != null && !idAttr.isBlank()) {
                    chave = idAttr.replaceFirst("(?i)^NFe", "").trim();
                }
            }
            if (chave == null || chave.isBlank()) {
                chave = firstTagText(doc, "chNFe");
            }

            String numero = firstTagText(doc, "nNF");
            String fornecedorNome = firstChildTagText(doc, "emit", "xNome");
            String fornecedorCnpj = formatarCnpj(firstChildTagText(doc, "emit", "CNPJ"));

            String dhEmi = firstTagText(doc, "dhEmi");
            if (dhEmi == null) {
                dhEmi = firstTagText(doc, "dEmi");
            }
            LocalDate dataEmissao = parseDataIso(dhEmi);

            String vNfStr = firstChildTagText(doc, "ICMSTot", "vNF");
            BigDecimal valorTotal = parseDecimalSeguro(vNfStr);

            List<ItemNotaDTO> itens = new ArrayList<>();
            NodeList detList = doc.getElementsByTagName("det");
            for (int i = 0; i < detList.getLength(); i++) {
                if (detList.item(i) instanceof Element det) {
                    String desc = firstTagText(det, "xProd");
                    String qtd = firstTagText(det, "qCom");
                    BigDecimal val = parseDecimalSeguro(firstTagText(det, "vProd"));
                    if (desc != null) {
                        itens.add(new ItemNotaDTO(desc, qtd, val));
                    }
                }
            }

            String descricao = montarDescricaoSugerida(numero, fornecedorNome, itens);
            String categoria = sugerirCategoria(descricao, itens);

            return new DadosNotaFiscalExtraidos(
                    numero,
                    chave,
                    fornecedorNome,
                    fornecedorCnpj,
                    valorTotal,
                    dataEmissao,
                    descricao,
                    categoria,
                    "XML_NFE",
                    itens
            );
        } catch (Exception ex) {
            log.warn("Falha ao fazer parse do XML de nota fiscal: {}", ex.getMessage());
            return new DadosNotaFiscalExtraidos(
                    null, null, null, null, null, null,
                    "Nota Fiscal XML (revisão pendente)",
                    null,
                    "XML_ERRO",
                    List.of()
            );
        }
    }

    private DadosNotaFiscalExtraidos extrairDePdfTexto(byte[] content) {
        try (PDDocument pdf = Loader.loadPDF(content)) {
            PDFTextStripper stripper = new PDFTextStripper();
            String texto = stripper.getText(pdf);
            if (texto == null || texto.isBlank()) {
                return new DadosNotaFiscalExtraidos(
                        null, null, null, null, null, null,
                        "Nota Fiscal PDF (sem texto selecionável)",
                        null,
                        "PDF_SEM_TEXTO",
                        List.of()
                );
            }

            String chave = firstMatch(CHAVE_NFE_PATTERN, texto.replaceAll("\\s+", " "));
            String cnpj = firstMatch(CNPJ_PATTERN, texto);
            String numero = firstMatch(NUMERO_NF_PATTERN, texto);
            String fornecedor = firstMatch(FORNECEDOR_PATTERN, texto);
            if (fornecedor != null) {
                fornecedor = fornecedor.trim();
            }

            BigDecimal valor = null;
            String valorStr = firstMatch(VALOR_TOTAL_PATTERN, texto);
            if (valorStr != null) {
                valor = parseMoedaBr(valorStr);
            }
            if (valor == null) {
                // Fallback: maior valor em R$ encontrado no texto
                Matcher m = MOEDA_BRL_PATTERN.matcher(texto);
                BigDecimal maior = null;
                while (m.find()) {
                    BigDecimal candidato = parseMoedaBr(m.group(1));
                    if (candidato != null && (maior == null || candidato.compareTo(maior) > 0)) {
                        maior = candidato;
                    }
                }
                valor = maior;
            }

            LocalDate dataEmissao = null;
            String dataStr = firstMatch(DATA_BR_PATTERN, texto);
            if (dataStr != null) {
                try {
                    dataEmissao = LocalDate.parse(dataStr, DateTimeFormatter.ofPattern("dd/MM/yyyy"));
                } catch (Exception ignored) {
                    // Ignora datas inválidas
                }
            }

            String descricao = montarDescricaoSugerida(numero, fornecedor, List.of());
            String categoria = sugerirCategoria(texto, List.of());

            return new DadosNotaFiscalExtraidos(
                    numero,
                    chave,
                    fornecedor,
                    cnpj,
                    valor,
                    dataEmissao,
                    descricao,
                    categoria,
                    "PDF_TEXTO",
                    List.of()
            );
        } catch (Exception ex) {
            log.warn("Falha ao extrair texto de PDF: {}", ex.getMessage());
            return new DadosNotaFiscalExtraidos(
                    null, null, null, null, null, null,
                    "Nota Fiscal PDF",
                    null,
                    "PDF_ERRO",
                    List.of()
            );
        }
    }

    private DadosNotaFiscalExtraidos tentarExtrairComGemini(String mimeType, byte[] content) {
        try {
            String base64 = Base64.getEncoder().encodeToString(content);
            String prompt = """
                    Extraia os dados desta nota fiscal ou recibo brasileiro e responda APENAS um JSON válido sem markdown, no formato:
                    {
                      "numeroDocumento": "string ou null",
                      "chaveAcessoNfe": "44 digitos ou null",
                      "fornecedorNome": "string ou null",
                      "fornecedorCnpj": "XX.XXX.XXX/XXXX-XX ou null",
                      "valorTotal": 1234.56,
                      "dataEmissao": "YYYY-MM-DD ou null",
                      "descricaoSugerida": "resumo curto da compra",
                      "categoriaSugerida": "Materiais de Construção | Mão de Obra | Equipamentos & Maquinário | Projetos & Licenças | Serviços Terceirizados | Outros"
                    }
                    """;

            Map<String, Object> body = Map.of(
                    "contents", List.of(Map.of(
                            "role", "user",
                            "parts", List.of(
                                    Map.of("text", prompt),
                                    Map.of("inline_data", Map.of("mime_type", mimeType, "data", base64))
                            )
                    )),
                    "generationConfig", Map.of("responseMimeType", "application/json")
            );

            JsonNode root = geminiClient.generateContent(body);
            String text = root.path("candidates").path(0).path("content").path("parts").path(0).path("text").asText();
            if (text == null || text.isBlank()) {
                return null;
            }

            JsonNode parsed = objectMapper.readTree(text);
            BigDecimal valor = parsed.hasNonNull("valorTotal") ? parsed.get("valorTotal").decimalValue() : null;
            LocalDate data = parseDataIso(parsed.path("dataEmissao").asText(null));

            return new DadosNotaFiscalExtraidos(
                    asTextOrNull(parsed, "numeroDocumento"),
                    asTextOrNull(parsed, "chaveAcessoNfe"),
                    asTextOrNull(parsed, "fornecedorNome"),
                    asTextOrNull(parsed, "fornecedorCnpj"),
                    valor,
                    data,
                    asTextOrNull(parsed, "descricaoSugerida"),
                    asTextOrNull(parsed, "categoriaSugerida"),
                    "GEMINI_MULTIMODAL",
                    List.of()
            );
        } catch (Exception ex) {
            log.warn("Não foi possível extrair nota via Gemini API: {}", ex.getMessage());
            return null;
        }
    }

    public boolean isGeminiHabilitado() {
        return geminiClient.isConfigurado();
    }

    private String montarDescricaoSugerida(String numero, String fornecedor, List<ItemNotaDTO> itens) {
        StringBuilder sb = new StringBuilder("NF");
        if (numero != null && !numero.isBlank()) {
            sb.append(" #").append(numero);
        }
        if (fornecedor != null && !fornecedor.isBlank()) {
            sb.append(" - ").append(fornecedor);
        } else if (!itens.isEmpty()) {
            sb.append(" - ").append(itens.getFirst().descricao());
        }
        String result = sb.toString();
        return result.length() > 200 ? result.substring(0, 200) : result;
    }

    private String sugerirCategoria(String texto, List<ItemNotaDTO> itens) {
        StringBuilder corpus = new StringBuilder();
        if (texto != null) {
            corpus.append(texto.toLowerCase(Locale.ROOT)).append(' ');
        }
        for (ItemNotaDTO item : itens) {
            if (item.descricao() != null) {
                corpus.append(item.descricao().toLowerCase(Locale.ROOT)).append(' ');
            }
        }
        String all = corpus.toString();
        if (all.contains("cimento") || all.contains("areia") || all.contains("brita")
                || all.contains("tijolo") || all.contains("aço") || all.contains("aco")
                || all.contains("concreto") || all.contains("porcelanato") || all.contains("tinta")
                || all.contains("telha") || all.contains("ferragem")) {
            return "Materiais de Construção";
        }
        if (all.contains("locação") || all.contains("locacao") || all.contains("betoneira")
                || all.contains("andaime") || all.contains("grua") || all.contains("maquin")) {
            return "Equipamentos & Maquinário";
        }
        if (all.contains("alvará") || all.contains("alvara") || all.contains("art")
                || all.contains("projeto") || all.contains("licença") || all.contains("licenca")) {
            return "Projetos & Licenças";
        }
        if (all.contains("caçamba") || all.contains("cacamba") || all.contains("entulho")
                || all.contains("terceiriz") || all.contains("instala")) {
            return "Serviços Terceirizados";
        }
        if (all.contains("pedreiro") || all.contains("diária") || all.contains("diaria")
                || all.contains("mão de obra") || all.contains("mao de obra") || all.contains("empreit")) {
            return "Mão de Obra";
        }
        return "Materiais de Construção";
    }

    private String firstTagText(Document doc, String tagName) {
        NodeList list = doc.getElementsByTagName(tagName);
        if (list.getLength() > 0 && list.item(0).getTextContent() != null) {
            String value = list.item(0).getTextContent().trim();
            return value.isEmpty() ? null : value;
        }
        return null;
    }

    private String firstTagText(Element parent, String tagName) {
        NodeList list = parent.getElementsByTagName(tagName);
        if (list.getLength() > 0 && list.item(0).getTextContent() != null) {
            String value = list.item(0).getTextContent().trim();
            return value.isEmpty() ? null : value;
        }
        return null;
    }

    private String firstChildTagText(Document doc, String parentTag, String childTag) {
        NodeList parents = doc.getElementsByTagName(parentTag);
        if (parents.getLength() > 0 && parents.item(0) instanceof Element parent) {
            return firstTagText(parent, childTag);
        }
        return null;
    }

    private String firstMatch(Pattern pattern, String text) {
        Matcher matcher = pattern.matcher(text);
        return matcher.find() ? matcher.group(1) : null;
    }

    private BigDecimal parseDecimalSeguro(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return new BigDecimal(raw.trim().replace(",", "."));
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private BigDecimal parseMoedaBr(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            String normalized = raw.trim();
            if (normalized.contains(",")) {
                normalized = normalized.replace(".", "").replace(",", ".");
            }
            return new BigDecimal(normalized);
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private LocalDate parseDataIso(String raw) {
        if (raw == null || raw.isBlank() || "null".equalsIgnoreCase(raw)) {
            return null;
        }
        try {
            String datePart = raw.length() >= 10 ? raw.substring(0, 10) : raw;
            return LocalDate.parse(datePart);
        } catch (Exception ex) {
            return null;
        }
    }

    private String formatarCnpj(String raw) {
        if (raw == null) {
            return null;
        }
        String digits = raw.replaceAll("\\D", "");
        if (digits.length() != 14) {
            return raw;
        }
        return String.format("%s.%s.%s/%s-%s",
                digits.substring(0, 2),
                digits.substring(2, 5),
                digits.substring(5, 8),
                digits.substring(8, 12),
                digits.substring(12, 14));
    }

    private String asTextOrNull(JsonNode node, String field) {
        JsonNode child = node.get(field);
        if (child == null || child.isNull()) {
            return null;
        }
        String value = child.asText().trim();
        return value.isEmpty() || "null".equalsIgnoreCase(value) ? null : value;
    }
}
