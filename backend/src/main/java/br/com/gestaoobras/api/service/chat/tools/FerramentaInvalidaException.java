package br.com.gestaoobras.api.service.chat.tools;

/** Argumentos inválidos ou ambíguos: a mensagem volta ao modelo para ele corrigir ou perguntar ao usuário. */
public class FerramentaInvalidaException extends RuntimeException {

    public FerramentaInvalidaException(String message) {
        super(message);
    }
}
