package br.com.gestaoobras.api.dto.chat;

import java.util.List;

public record ChatConversaDTO(Long id, String titulo, List<ChatMensagemDTO> mensagens) {}
