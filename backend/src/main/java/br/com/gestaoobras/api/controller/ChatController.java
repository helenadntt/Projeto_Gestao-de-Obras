package br.com.gestaoobras.api.controller;

import br.com.gestaoobras.api.dto.chat.ChatAcaoDTO;
import br.com.gestaoobras.api.dto.chat.ChatConversaDTO;
import br.com.gestaoobras.api.dto.chat.ChatMensagemRequestDTO;
import br.com.gestaoobras.api.dto.chat.ChatRespostaDTO;
import br.com.gestaoobras.api.dto.chat.ChatStatusDTO;
import br.com.gestaoobras.api.service.chat.ChatService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/chat")
@RequiredArgsConstructor
@Tag(name = "Assistente", description = "Assistente virtual com IA, ferramentas autorizadas e confirmação de ações")
public class ChatController {

    private final ChatService chatService;

    @GetMapping("/status")
    @Operation(summary = "Informa se o provedor de IA está configurado")
    public ChatStatusDTO status() {
        return chatService.status();
    }

    @GetMapping("/conversas/atual")
    @Operation(summary = "Conversa mais recente do usuário (204 se não houver)")
    public ResponseEntity<ChatConversaDTO> conversaAtual() {
        ChatConversaDTO conversa = chatService.conversaAtual();
        return conversa == null ? ResponseEntity.noContent().build() : ResponseEntity.ok(conversa);
    }

    @DeleteMapping("/conversas/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Apaga uma conversa do próprio usuário")
    public void excluirConversa(@PathVariable Long id) {
        chatService.excluirConversa(id);
    }

    @PostMapping("/mensagens")
    @Operation(summary = "Envia uma mensagem ao assistente")
    public ChatRespostaDTO enviar(@Valid @RequestBody ChatMensagemRequestDTO dto) {
        return chatService.enviar(dto);
    }

    @PostMapping("/acoes/{id}/confirmar")
    @Operation(summary = "Confirma e executa (uma única vez) uma ação proposta pelo assistente")
    public ChatRespostaDTO confirmar(@PathVariable Long id) {
        return chatService.confirmarAcao(id);
    }

    @PostMapping("/acoes/{id}/cancelar")
    @Operation(summary = "Cancela uma ação proposta pelo assistente")
    public ChatAcaoDTO cancelar(@PathVariable Long id) {
        return chatService.cancelarAcao(id);
    }
}
