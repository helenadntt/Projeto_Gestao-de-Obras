package br.com.gestaoobras.api.ai;

/** Mensagem de histórico em texto (turnos anteriores já concluídos). */
public record AiMensagem(Papel papel, String texto) {

    public enum Papel { USUARIO, ASSISTENTE }
}
