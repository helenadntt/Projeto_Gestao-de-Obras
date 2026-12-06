package br.com.gestaoobras.api.dto.voz;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ComandoVozRequestDTO(
        @Schema(example = "Registrar despesa de R$ 2.400,00 de cimento na obra Residencial Parque das Flores pago hoje")
        @NotBlank(message = "A transcrição do comando de voz é obrigatória.")
        @Size(max = 1000, message = "A transcrição deve ter no máximo 1000 caracteres.")
        String transcricao,

        @Schema(example = "1", description = "Obra padrão caso o usuário não cite o nome da obra na fala")
        Long obraIdPadrao,

        @Schema(example = "false", description = "Quando true, registra o lançamento ou atualização imediatamente na API")
        boolean executarAutomaticamente
) {}
