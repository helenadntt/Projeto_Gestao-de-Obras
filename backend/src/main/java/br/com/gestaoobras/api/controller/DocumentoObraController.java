package br.com.gestaoobras.api.controller;

import br.com.gestaoobras.api.domain.enums.FormatoExportacaoDocumento;
import br.com.gestaoobras.api.domain.enums.StatusPagamento;
import br.com.gestaoobras.api.domain.enums.TipoDocumento;
import br.com.gestaoobras.api.dto.documento.DocumentoObraResponseDTO;
import br.com.gestaoobras.api.dto.documento.RegistrarLancamentoDocumentoDTO;
import br.com.gestaoobras.api.service.DocumentoExportService.ExportedFile;
import br.com.gestaoobras.api.service.DocumentoObraService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequiredArgsConstructor
@Tag(name = "Documentos & Notas Fiscais", description = "Importação, leitura automática de NF-e/PDF/Imagem, armazenamento e exportação em PDF/JPG/JPEG/PNG/ZIP")
public class DocumentoObraController {

    private final DocumentoObraService documentoService;

    @Operation(summary = "Listar documentos e notas fiscais de uma obra")
    @GetMapping("/obras/{obraId}/documentos")
    public ResponseEntity<List<DocumentoObraResponseDTO>> listarPorObra(
            @PathVariable Long obraId,
            @RequestParam(required = false) TipoDocumento tipoDocumento
    ) {
        return ResponseEntity.ok(documentoService.listarPorObra(obraId, tipoDocumento));
    }

    @Operation(summary = "Buscar documento por ID")
    @GetMapping("/documentos/{id}")
    public ResponseEntity<DocumentoObraResponseDTO> buscarPorId(@PathVariable Long id) {
        return ResponseEntity.ok(documentoService.buscarPorId(id));
    }

    @Operation(
            summary = "Importar e ler nota fiscal (XML, PDF, JPG, JPEG ou PNG)",
            description = "Extrai automaticamente fornecedor, CNPJ, valor, data e itens. Quando registrarLancamento=true, cria a despesa e já desconta do orçamento nos dashboards."
    )
    @PostMapping(value = "/obras/{obraId}/documentos/nota-fiscal", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<DocumentoObraResponseDTO> importarNotaFiscal(
            @PathVariable Long obraId,
            @RequestPart("arquivo") MultipartFile arquivo,
            @RequestParam(defaultValue = "true") boolean registrarLancamento,
            @RequestParam(required = false) Long centroCustoId,
            @RequestParam(defaultValue = "PAGO") StatusPagamento statusPagamento,
            @RequestParam(required = false) BigDecimal valor,
            @RequestParam(required = false) String descricao,
            @RequestParam(required = false) String fornecedorNome,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataEmissao,
            @RequestParam(defaultValue = "false") boolean visivelCliente
    ) {
        DocumentoObraResponseDTO criado = documentoService.importarNotaFiscal(
                obraId, arquivo, registrarLancamento, centroCustoId, statusPagamento,
                valor, descricao, fornecedorNome, dataEmissao, visivelCliente
        );
        return ResponseEntity
                .created(URI.create("/api/documentos/" + criado.id()))
                .body(criado);
    }

    @Operation(
            summary = "Armazenar documento extra da obra (contrato, boleto, alvará, orçamento, ART, recibo)",
            description = "Endpoint genérico utilizado pelo frontend e pelos scripts de ingestão de documentos extras."
    )
    @PostMapping(value = "/obras/{obraId}/documentos", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<DocumentoObraResponseDTO> importarDocumentoGenerico(
            @PathVariable Long obraId,
            @RequestPart("arquivo") MultipartFile arquivo,
            @RequestParam(defaultValue = "OUTROS") TipoDocumento tipoDocumento,
            @RequestParam(required = false) String numeroDocumento,
            @RequestParam(required = false) String fornecedorNome,
            @RequestParam(required = false) String fornecedorCnpj,
            @RequestParam(required = false) BigDecimal valorExtraido,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataEmissao,
            @RequestParam(required = false) String metadadosJson,
            @RequestParam(defaultValue = "false") boolean visivelCliente,
            @RequestParam(defaultValue = "false") boolean registrarLancamento,
            @RequestParam(required = false) Long centroCustoId
    ) {
        DocumentoObraResponseDTO criado = documentoService.importarDocumentoGenerico(
                obraId, arquivo, tipoDocumento, numeroDocumento, fornecedorNome, fornecedorCnpj,
                valorExtraido, dataEmissao, metadadosJson, visivelCliente, registrarLancamento, centroCustoId
        );
        return ResponseEntity
                .created(URI.create("/api/documentos/" + criado.id()))
                .body(criado);
    }

    @Operation(summary = "Confirmar dados e registrar lançamento financeiro a partir de um documento armazenado")
    @PostMapping("/documentos/{id}/registrar-lancamento")
    public ResponseEntity<DocumentoObraResponseDTO> registrarLancamento(
            @PathVariable Long id,
            @Valid @RequestBody RegistrarLancamentoDocumentoDTO dto
    ) {
        return ResponseEntity.ok(documentoService.registrarLancamentoDeDocumento(id, dto));
    }

    @Operation(
            summary = "Exportar / baixar nota fiscal ou documento em ORIGINAL, PDF, JPG, JPEG ou PNG",
            description = "Converte automaticamente entre PDF, imagens (JPG/JPEG/PNG) e XML."
    )
    @GetMapping("/documentos/{id}/export")
    public ResponseEntity<byte[]> exportar(
            @PathVariable Long id,
            @RequestParam(defaultValue = "ORIGINAL") FormatoExportacaoDocumento formato
    ) {
        ExportedFile exported = documentoService.exportarDocumento(id, formato);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType(exported.contentType()));
        headers.setContentDisposition(
                ContentDisposition.attachment()
                        .filename(exported.filename(), StandardCharsets.UTF_8)
                        .build()
        );
        return ResponseEntity.ok().headers(headers).body(exported.bytes());
    }

    @Operation(summary = "Baixar pacote ZIP com todas as notas fiscais e documentos da obra no formato desejado")
    @GetMapping("/obras/{obraId}/documentos/pacote")
    public ResponseEntity<byte[]> exportarPacote(
            @PathVariable Long obraId,
            @RequestParam(defaultValue = "PDF") FormatoExportacaoDocumento formato
    ) {
        byte[] zip = documentoService.exportarPacoteObra(obraId, formato);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType("application/zip"));
        headers.setContentDisposition(
                ContentDisposition.attachment()
                        .filename("obra-" + obraId + "-documentos-" + formato.name().toLowerCase() + ".zip")
                        .build()
        );
        return ResponseEntity.ok().headers(headers).body(zip);
    }

    @Operation(summary = "Excluir documento armazenado")
    @DeleteMapping("/documentos/{id}")
    public ResponseEntity<Void> excluir(@PathVariable Long id) {
        documentoService.excluir(id);
        return ResponseEntity.noContent().build();
    }
}
