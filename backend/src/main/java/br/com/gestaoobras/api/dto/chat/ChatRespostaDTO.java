package br.com.gestaoobras.api.dto.chat;

public record ChatRespostaDTO(Long conversaId, ChatMensagemDTO mensagem, boolean iaDisponivel) {}
