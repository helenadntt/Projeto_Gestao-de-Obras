package br.com.gestaoobras.api.dto.chat;

import br.com.gestaoobras.api.domain.entity.ChatAcao;
import br.com.gestaoobras.api.domain.enums.StatusAcaoChat;

import java.time.OffsetDateTime;

public record ChatAcaoDTO(
        Long id,
        String ferramenta,
        String titulo,
        String resumo,
        StatusAcaoChat status,
        String resultado,
        String erro,
        OffsetDateTime expiraEm
) {
    public static ChatAcaoDTO de(ChatAcao a) {
        return new ChatAcaoDTO(a.getId(), a.getFerramenta(), a.getTitulo(), a.getResumo(), a.getStatus(),
                a.getResultado(), a.getErro(), a.getExpiraEm());
    }
}
