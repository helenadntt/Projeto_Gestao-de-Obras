package br.com.gestaoobras.api.dto.chat;

import br.com.gestaoobras.api.domain.enums.PapelMensagemChat;

import java.time.OffsetDateTime;
import java.util.List;

public record ChatMensagemDTO(
        Long id,
        PapelMensagemChat papel,
        String conteudo,
        List<ChatAcaoDTO> acoes,
        List<AcaoClienteDTO> acoesCliente,
        List<String> fontes,
        OffsetDateTime criadaEm
) {}
