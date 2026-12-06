package br.com.gestaoobras.api.dto.chat;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ChatMensagemRequestDTO(
        Long conversaId,

        @NotBlank(message = "Digite uma mensagem.")
        @Size(max = 2000, message = "A mensagem deve ter no máximo 2000 caracteres.")
        String mensagem,

        @Size(max = 200)
        String paginaAtual
) {}
