package br.com.gestaoobras.api.controller;

import br.com.gestaoobras.api.dto.voz.ComandoVozInterpretadoDTO;
import br.com.gestaoobras.api.dto.voz.ComandoVozRequestDTO;
import br.com.gestaoobras.api.service.VozCommandService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/voz")
@RequiredArgsConstructor
@Tag(name = "Captura de Voz", description = "Interpretação de comandos falados em português e registro automático na obra")
public class VozController {

    private final VozCommandService vozCommandService;

    @Operation(
            summary = "Interpretar (e opcionalmente executar) comando de voz",
            description = "Converte fala transcrita em português (ex.: 'Despesa de R$ 1.500 de cimento na obra Solar pago hoje' ou 'Atualizar progresso da obra Solar para 80%') em ação estruturada."
    )
    @PostMapping("/interpretar")
    public ResponseEntity<ComandoVozInterpretadoDTO> interpretar(
            @Valid @RequestBody ComandoVozRequestDTO request
    ) {
        return ResponseEntity.ok(vozCommandService.interpretar(request));
    }
}
