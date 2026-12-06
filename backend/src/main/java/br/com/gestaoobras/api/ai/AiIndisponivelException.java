package br.com.gestaoobras.api.ai;

/** O provedor de IA não está configurado ou falhou após as tentativas permitidas. */
public class AiIndisponivelException extends RuntimeException {

    public AiIndisponivelException(String message) {
        super(message);
    }

    public AiIndisponivelException(String message, Throwable cause) {
        super(message, cause);
    }
}
