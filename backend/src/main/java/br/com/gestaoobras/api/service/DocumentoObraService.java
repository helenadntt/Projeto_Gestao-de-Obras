package br.com.gestaoobras.api.service;

import br.com.gestaoobras.api.domain.entity.CentroCusto;
import br.com.gestaoobras.api.domain.entity.DocumentoObra;
import br.com.gestaoobras.api.domain.entity.LancamentoFinanceiro;
import br.com.gestaoobras.api.domain.entity.Obra;
import br.com.gestaoobras.api.domain.enums.FormatoExportacaoDocumento;
import br.com.gestaoobras.api.domain.enums.StatusObra;
import br.com.gestaoobras.api.domain.enums.StatusPagamento;
import br.com.gestaoobras.api.domain.enums.StatusProcessamentoDocumento;
import br.com.gestaoobras.api.domain.enums.TipoDocumento;
import br.com.gestaoobras.api.domain.enums.TipoLancamento;
import br.com.gestaoobras.api.dto.documento.DadosNotaFiscalExtraidos;
import br.com.gestaoobras.api.dto.documento.DocumentoObraResponseDTO;
import br.com.gestaoobras.api.dto.documento.RegistrarLancamentoDocumentoDTO;
import br.com.gestaoobras.api.dto.lancamento.LancamentoRequestDTO;
import br.com.gestaoobras.api.dto.lancamento.LancamentoResponseDTO;
import br.com.gestaoobras.api.exception.BusinessRuleException;
import br.com.gestaoobras.api.exception.ConflictException;
import br.com.gestaoobras.api.exception.ResourceNotFoundException;
import br.com.gestaoobras.api.mapper.DocumentoObraMapper;
import br.com.gestaoobras.api.repository.CentroCustoRepository;
import br.com.gestaoobras.api.repository.DocumentoObraRepository;
import br.com.gestaoobras.api.repository.LancamentoFinanceiroRepository;
import br.com.gestaoobras.api.service.DocumentoExportService.ExportedFile;
import br.com.gestaoobras.api.service.storage.FileStorageService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class DocumentoObraService {

    private final DocumentoObraRepository documentoRepository;
    private final ObraService obraService;
    private final LancamentoFinanceiroService lancamentoService;
    private final LancamentoFinanceiroRepository lancamentoRepository;
    private final CentroCustoRepository centroCustoRepository;
    private final FileStorageService storageService;
    private final NotaFiscalExtractorService extractorService;
    private final DocumentoExportService exportService;
    private final DocumentoObraMapper mapper;
    private final ObjectMapper objectMapper;

    @Transactional(readOnly = true)
    public List<DocumentoObraResponseDTO> listarPorObra(Long obraId, TipoDocumento tipoDocumento) {
        obraService.buscarEntidade(obraId);
        List<DocumentoObra> lista = tipoDocumento != null
                ? documentoRepository.findAllByObraIdAndTipoDocumentoOrderByCreatedAtDesc(obraId, tipoDocumento)
                : documentoRepository.findAllByObraIdOrderByCreatedAtDesc(obraId);
        return lista.stream().map(mapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public DocumentoObraResponseDTO buscarPorId(Long id) {
        return mapper.toResponse(buscarEntidade(id));
    }

    @Transactional
    public DocumentoObraResponseDTO importarNotaFiscal(
            Long obraId,
            MultipartFile file,
            boolean registrarLancamento,
            Long centroCustoId,
            StatusPagamento statusPagamento,
            BigDecimal valorManual,
            String descricaoManual,
            String fornecedorManual,
            LocalDate dataEmissaoManual,
            boolean visivelCliente
    ) {
        validarArquivo(file);
        Obra obra = obraService.buscarEntidade(obraId);

        byte[] bytes = lerBytes(file);
        String nomeOriginal = sanitizeFilename(file.getOriginalFilename());
        String mimeType = resolveMimeType(file.getContentType(), nomeOriginal);

        DadosNotaFiscalExtraidos extraidos = extractorService.extrair(nomeOriginal, mimeType, bytes);

        if (extraidos.chaveAcessoNfe() != null
                && !extraidos.chaveAcessoNfe().isBlank()
                && documentoRepository.existsByObraIdAndChaveAcessoNfe(obraId, extraidos.chaveAcessoNfe())) {
            throw new ConflictException(
                    "Esta nota fiscal (chave " + extraidos.chaveAcessoNfe() + ") já foi importada para esta obra."
            );
        }

        BigDecimal valorFinal = valorManual != null ? valorManual : extraidos.valorTotal();
        String fornecedorFinal = notBlankOrFallback(fornecedorManual, extraidos.fornecedorNome());
        LocalDate dataFinal = dataEmissaoManual != null
                ? dataEmissaoManual
                : (extraidos.dataEmissao() != null ? extraidos.dataEmissao() : LocalDate.now());
        String descricaoFinal = notBlankOrFallback(
                descricaoManual,
                notBlankOrFallback(extraidos.descricaoSugerida(), "Nota Fiscal - " + nomeOriginal)
        );

        String storageKey = storageService.store(obraId, nomeOriginal, bytes);

        StatusProcessamentoDocumento statusProc = valorFinal != null && valorFinal.compareTo(BigDecimal.ZERO) > 0
                ? StatusProcessamentoDocumento.PROCESSADO
                : StatusProcessamentoDocumento.REVISAO_PENDENTE;

        DocumentoObra doc = DocumentoObra.builder()
                .obra(obra)
                .tipoDocumento(TipoDocumento.NOTA_FISCAL)
                .nomeOriginal(nomeOriginal)
                .mimeType(mimeType)
                .tamanhoBytes((long) bytes.length)
                .storageKey(storageKey)
                .numeroDocumento(extraidos.numeroDocumento())
                .chaveAcessoNfe(extraidos.chaveAcessoNfe())
                .fornecedorNome(fornecedorFinal)
                .fornecedorCnpj(extraidos.fornecedorCnpj())
                .valorExtraido(valorFinal)
                .dataEmissao(dataFinal)
                .metadadosJson(toJsonSafe(extraidos))
                .statusProcessamento(statusProc)
                .visivelCliente(visivelCliente)
                .build();

        DocumentoObra salvo = documentoRepository.save(doc);

        if (registrarLancamento && valorFinal != null && valorFinal.compareTo(BigDecimal.ZERO) > 0
                && obra.getStatus() != StatusObra.CANCELADA) {
            Long ccId = resolverCentroCustoSugerido(centroCustoId, extraidos.categoriaSugerida());
            StatusPagamento stPag = statusPagamento != null ? statusPagamento : StatusPagamento.PAGO;
            LancamentoRequestDTO lancReq = new LancamentoRequestDTO(
                    obraId,
                    ccId,
                    truncar(descricaoFinal, 200),
                    TipoLancamento.DESPESA,
                    valorFinal,
                    dataFinal,
                    stPag == StatusPagamento.PAGO ? dataFinal : null,
                    stPag,
                    "/api/documentos/" + salvo.getId() + "/export?formato=ORIGINAL",
                    montarObservacaoNota(extraidos, fornecedorFinal)
            );
            LancamentoResponseDTO lancCriado = lancamentoService.criar(lancReq);
            LancamentoFinanceiro lancRef = lancamentoRepository.getReferenceById(lancCriado.id());
            salvo.setLancamento(lancRef);
            salvo = documentoRepository.save(salvo);
        }

        return mapper.toResponse(salvo);
    }

    @Transactional
    public DocumentoObraResponseDTO importarDocumentoGenerico(
            Long obraId,
            MultipartFile file,
            TipoDocumento tipoDocumento,
            String numeroDocumento,
            String fornecedorNome,
            String fornecedorCnpj,
            BigDecimal valorExtraido,
            LocalDate dataEmissao,
            String metadadosJson,
            boolean visivelCliente,
            boolean registrarLancamento,
            Long centroCustoId
    ) {
        validarArquivo(file);
        Obra obra = obraService.buscarEntidade(obraId);
        byte[] bytes = lerBytes(file);
        String nomeOriginal = sanitizeFilename(file.getOriginalFilename());
        String mimeType = resolveMimeType(file.getContentType(), nomeOriginal);
        String storageKey = storageService.store(obraId, nomeOriginal, bytes);

        DocumentoObra doc = DocumentoObra.builder()
                .obra(obra)
                .tipoDocumento(tipoDocumento != null ? tipoDocumento : TipoDocumento.OUTROS)
                .nomeOriginal(nomeOriginal)
                .mimeType(mimeType)
                .tamanhoBytes((long) bytes.length)
                .storageKey(storageKey)
                .numeroDocumento(numeroDocumento)
                .fornecedorNome(fornecedorNome)
                .fornecedorCnpj(fornecedorCnpj)
                .valorExtraido(valorExtraido)
                .dataEmissao(dataEmissao)
                .metadadosJson(metadadosJson)
                .statusProcessamento(StatusProcessamentoDocumento.PROCESSADO)
                .visivelCliente(visivelCliente)
                .build();

        DocumentoObra salvo = documentoRepository.save(doc);

        if (registrarLancamento && valorExtraido != null && valorExtraido.compareTo(BigDecimal.ZERO) > 0
                && obra.getStatus() != StatusObra.CANCELADA) {
            LocalDate dataComp = dataEmissao != null ? dataEmissao : LocalDate.now();
            String desc = (fornecedorNome != null && !fornecedorNome.isBlank())
                    ? doc.getTipoDocumento() + " - " + fornecedorNome
                    : doc.getTipoDocumento() + " - " + nomeOriginal;
            LancamentoRequestDTO lancReq = new LancamentoRequestDTO(
                    obraId,
                    centroCustoId,
                    truncar(desc, 200),
                    TipoLancamento.DESPESA,
                    valorExtraido,
                    dataComp,
                    null,
                    StatusPagamento.PENDENTE,
                    "/api/documentos/" + salvo.getId() + "/export?formato=ORIGINAL",
                    "Importado automaticamente via documento #" + salvo.getId()
            );
            LancamentoResponseDTO lancCriado = lancamentoService.criar(lancReq);
            salvo.setLancamento(lancamentoRepository.getReferenceById(lancCriado.id()));
            salvo = documentoRepository.save(salvo);
        }

        return mapper.toResponse(salvo);
    }

    @Transactional
    public DocumentoObraResponseDTO registrarLancamentoDeDocumento(Long documentoId, RegistrarLancamentoDocumentoDTO dto) {
        DocumentoObra doc = buscarEntidade(documentoId);
        if (doc.getLancamento() != null) {
            throw new ConflictException("Este documento já está vinculado ao lançamento #" + doc.getLancamento().getId());
        }

        StatusPagamento stPag = dto.statusPagamento() != null ? dto.statusPagamento() : StatusPagamento.PAGO;
        LancamentoRequestDTO lancReq = new LancamentoRequestDTO(
                doc.getObra().getId(),
                dto.centroCustoId(),
                dto.descricao(),
                dto.tipo() != null ? dto.tipo() : TipoLancamento.DESPESA,
                dto.valor(),
                dto.dataCompetencia(),
                stPag == StatusPagamento.PAGO ? dto.dataPagamento() : null,
                stPag,
                "/api/documentos/" + doc.getId() + "/export?formato=ORIGINAL",
                dto.observacoes()
        );

        LancamentoResponseDTO lancCriado = lancamentoService.criar(lancReq);
        doc.setLancamento(lancamentoRepository.getReferenceById(lancCriado.id()));
        doc.setValorExtraido(dto.valor());
        doc.setDataEmissao(dto.dataCompetencia());
        doc.setStatusProcessamento(StatusProcessamentoDocumento.PROCESSADO);

        return mapper.toResponse(documentoRepository.save(doc));
    }

    @Transactional(readOnly = true)
    public ExportedFile exportarDocumento(Long id, FormatoExportacaoDocumento formato) {
        DocumentoObra doc = buscarEntidade(id);
        byte[] original = storageService.load(doc.getStorageKey());
        return exportService.exportar(doc, original, formato);
    }

    @Transactional(readOnly = true)
    public byte[] exportarPacoteObra(Long obraId, FormatoExportacaoDocumento formato) {
        obraService.buscarEntidade(obraId);
        List<DocumentoObra> docs = documentoRepository.findAllByObraIdOrderByCreatedAtDesc(obraId);
        if (docs.isEmpty()) {
            throw new ResourceNotFoundException("Nenhum documento armazenado encontrado para esta obra.");
        }
        List<ExportedFile> files = new ArrayList<>();
        for (DocumentoObra doc : docs) {
            byte[] bytes = storageService.load(doc.getStorageKey());
            files.add(exportService.exportar(doc, bytes, formato));
        }
        return exportService.criarPacoteZip(files);
    }

    @Transactional
    public void excluir(Long id) {
        DocumentoObra doc = buscarEntidade(id);
        String key = doc.getStorageKey();
        documentoRepository.delete(doc);
        storageService.delete(key);
    }

    private DocumentoObra buscarEntidade(Long id) {
        return documentoRepository.findWithDetailsById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Documento não encontrado com ID: " + id));
    }

    private void validarArquivo(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessRuleException("Selecione um arquivo válido para envio.");
        }
    }

    private byte[] lerBytes(MultipartFile file) {
        try {
            return file.getBytes();
        } catch (IOException ex) {
            throw new BusinessRuleException("Falha ao ler conteúdo do arquivo enviado.");
        }
    }

    private Long resolverCentroCustoSugerido(Long centroCustoId, String categoriaSugerida) {
        if (centroCustoId != null) {
            return centroCustoId;
        }
        if (categoriaSugerida == null || categoriaSugerida.isBlank()) {
            return null;
        }
        return centroCustoRepository.findAllByAtivoTrueOrderByNomeAsc().stream()
                .filter(cc -> cc.getNome().equalsIgnoreCase(categoriaSugerida))
                .map(CentroCusto::getId)
                .findFirst()
                .orElse(null);
    }

    private String montarObservacaoNota(DadosNotaFiscalExtraidos extraidos, String fornecedor) {
        StringBuilder sb = new StringBuilder("Registrado via importação de nota fiscal");
        if (extraidos.fonteExtracao() != null) {
            sb.append(" (").append(extraidos.fonteExtracao()).append(")");
        }
        if (fornecedor != null) {
            sb.append(" | Fornecedor: ").append(fornecedor);
        }
        if (extraidos.fornecedorCnpj() != null) {
            sb.append(" | CNPJ: ").append(extraidos.fornecedorCnpj());
        }
        if (extraidos.chaveAcessoNfe() != null) {
            sb.append(" | Chave NF-e: ").append(extraidos.chaveAcessoNfe());
        }
        return sb.toString();
    }

    private String toJsonSafe(Object obj) {
        try {
            return objectMapper.writeValueAsString(obj);
        } catch (JsonProcessingException ex) {
            return null;
        }
    }

    private String sanitizeFilename(String name) {
        if (name == null || name.isBlank()) {
            return "documento";
        }
        return name.replaceAll("[\\\\/]", "_").trim();
    }

    private String resolveMimeType(String contentType, String filename) {
        if (contentType != null && !contentType.isBlank() && !"application/octet-stream".equalsIgnoreCase(contentType)) {
            return contentType;
        }
        String lower = filename.toLowerCase(Locale.ROOT);
        if (lower.endsWith(".xml")) return "application/xml";
        if (lower.endsWith(".pdf")) return "application/pdf";
        if (lower.endsWith(".jpg") || lower.endsWith(".jpeg")) return "image/jpeg";
        if (lower.endsWith(".png")) return "image/png";
        if (lower.endsWith(".csv")) return "text/csv";
        return "application/octet-stream";
    }

    private String notBlankOrFallback(String primary, String fallback) {
        return (primary != null && !primary.isBlank()) ? primary.trim() : fallback;
    }

    private String truncar(String value, int max) {
        if (value == null) return null;
        return value.length() > max ? value.substring(0, max) : value;
    }
}
