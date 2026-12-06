package br.com.gestaoobras.api.controller;

import br.com.gestaoobras.api.domain.enums.FormatoRelatorioCliente;
import br.com.gestaoobras.api.dto.relatorio.RelatorioClienteObraDTO;
import br.com.gestaoobras.api.service.DocumentoExportService.ExportedFile;
import br.com.gestaoobras.api.service.RelatorioClienteService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;

@RestController
@RequestMapping("/obras/{obraId}/relatorio-cliente")
@RequiredArgsConstructor
@Tag(name = "Relatórios para Clientes", description = "Exportação sanitizada do progresso e financeiro da obra sem dados sensíveis (PDF, JPG, PNG, CSV)")
public class RelatorioClienteController {

    private final RelatorioClienteService relatorioClienteService;

    @Operation(
            summary = "Obter pré-visualização JSON do relatório do cliente (sem dados sensíveis)",
            description = "Retorna apenas progresso físico, cronograma e resumo financeiro agregado, omitindo observações internas, fornecedores e lançamentos cancelados."
    )
    @GetMapping
    public ResponseEntity<RelatorioClienteObraDTO> obterRelatorio(
            @PathVariable Long obraId,
            @RequestParam(defaultValue = "false") boolean ocultarValoresAbsolutos,
            @RequestParam(defaultValue = "true") boolean incluirCategorias
    ) {
        return ResponseEntity.ok(
                relatorioClienteService.gerarDadosCliente(obraId, ocultarValoresAbsolutos, incluirCategorias)
        );
    }

    @Operation(
            summary = "Exportar relatório do cliente em PDF, JPG, PNG ou CSV",
            description = "Gera arquivo pronto para envio ao cliente via e-mail ou WhatsApp ocultando dados internos confidenciais."
    )
    @GetMapping("/export")
    public ResponseEntity<byte[]> exportar(
            @PathVariable Long obraId,
            @RequestParam(defaultValue = "PDF") FormatoRelatorioCliente formato,
            @RequestParam(defaultValue = "false") boolean ocultarValoresAbsolutos,
            @RequestParam(defaultValue = "true") boolean incluirCategorias
    ) {
        ExportedFile file = relatorioClienteService.exportarRelatorio(
                obraId, formato, ocultarValoresAbsolutos, incluirCategorias
        );
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType(file.contentType()));
        headers.setContentDisposition(
                ContentDisposition.attachment()
                        .filename(file.filename(), StandardCharsets.UTF_8)
                        .build()
        );
        return ResponseEntity.ok().headers(headers).body(file.bytes());
    }
}
