package br.com.gestaoobras.api.controller;

import br.com.gestaoobras.api.dto.configuracao.AparenciaResponseDTO;
import br.com.gestaoobras.api.dto.configuracao.AparenciaUpdateDTO;
import br.com.gestaoobras.api.service.AparenciaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.concurrent.TimeUnit;

@RestController
@RequestMapping("/configuracoes/aparencia")
@RequiredArgsConstructor
@Tag(name = "Configurações", description = "Identidade visual da empresa (nome, cor, tema e logo)")
public class AparenciaController {

    private final AparenciaService service;

    @GetMapping
    @Operation(summary = "Obtém a identidade visual atual da empresa")
    public AparenciaResponseDTO obter() {
        return service.obter();
    }

    @PutMapping
    @Operation(summary = "Atualiza nome, cor primária e tema padrão")
    public AparenciaResponseDTO atualizar(@Valid @RequestBody AparenciaUpdateDTO dto) {
        return service.atualizar(dto);
    }

    @PostMapping(path = "/logo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Envia o logo da empresa (PNG, JPG ou WEBP, até 2 MB)")
    public AparenciaResponseDTO enviarLogo(@RequestParam("arquivo") MultipartFile arquivo) {
        return service.salvarLogo(arquivo);
    }

    @DeleteMapping("/logo")
    @Operation(summary = "Remove o logo da empresa")
    public AparenciaResponseDTO removerLogo() {
        return service.removerLogo();
    }

    @GetMapping("/logo")
    @Operation(summary = "Baixa o logo da empresa")
    public ResponseEntity<byte[]> logo() {
        AparenciaService.Logo logo = service.carregarLogo();
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(logo.mimeType()))
                // A URL do frontend inclui ?v=<logoVersao>, então o cache longo é seguro.
                .cacheControl(CacheControl.maxAge(30, TimeUnit.DAYS).cachePublic())
                .header("X-Content-Type-Options", "nosniff")
                .body(logo.conteudo());
    }
}
