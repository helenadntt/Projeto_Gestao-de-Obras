package br.com.gestaoobras.api.ai;

import java.util.List;

/**
 * Fronteira entre o assistente e o modelo de linguagem. Trocar de provedor (Gemini, Claude, OpenAI)
 * significa escrever outra implementação desta interface; ferramentas, histórico e frontend não mudam.
 */
public interface AiChatProvider {

    boolean isDisponivel();

    /** Nome legível do provedor/modelo, registrado nos metadados das mensagens. */
    String identificacao();

    /**
     * Inicia uma rodada de conversa. A {@link AiConversa} devolvida guarda o estado específico do provedor
     * (ex.: assinaturas de raciocínio) para continuar o laço de ferramentas.
     */
    AiConversa iniciar(String instrucoesSistema, List<AiMensagem> historico, List<AiFerramenta> ferramentas);
}
