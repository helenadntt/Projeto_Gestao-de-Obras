package br.com.gestaoobras.api.support;

import br.com.gestaoobras.api.ai.AiChamadaFerramenta;
import br.com.gestaoobras.api.ai.AiChatProvider;
import br.com.gestaoobras.api.ai.AiConversa;
import br.com.gestaoobras.api.ai.AiFerramenta;
import br.com.gestaoobras.api.ai.AiMensagem;
import br.com.gestaoobras.api.ai.AiResposta;
import br.com.gestaoobras.api.ai.AiResultadoFerramenta;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Map;

/** Provedor de IA determinístico para testes: devolve respostas roteirizadas e registra o que recebeu. */
public class RoteiroAiProvider implements AiChatProvider {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private final Deque<AiResposta> roteiro = new ArrayDeque<>();
    public final List<List<AiResultadoFerramenta>> resultadosRecebidos = new ArrayList<>();
    public List<AiFerramenta> ultimasFerramentasDeclaradas = List.of();
    public String ultimasInstrucoes;
    public boolean disponivel = true;

    public void reiniciar() {
        roteiro.clear();
        resultadosRecebidos.clear();
        ultimasFerramentasDeclaradas = List.of();
        ultimasInstrucoes = null;
        disponivel = true;
    }

    public RoteiroAiProvider chamar(String ferramenta, Map<String, Object> args) {
        ObjectNode node = MAPPER.valueToTree(args);
        roteiro.add(new AiResposta("", List.of(new AiChamadaFerramenta(ferramenta, node))));
        return this;
    }

    public RoteiroAiProvider responder(String texto) {
        roteiro.add(new AiResposta(texto, List.of()));
        return this;
    }

    @Override
    public boolean isDisponivel() {
        return disponivel;
    }

    @Override
    public String identificacao() {
        return "roteiro-teste";
    }

    @Override
    public AiConversa iniciar(String instrucoes, List<AiMensagem> historico, List<AiFerramenta> ferramentas) {
        ultimasInstrucoes = instrucoes;
        ultimasFerramentasDeclaradas = ferramentas;
        return new AiConversa() {
            @Override
            public AiResposta gerar() {
                return roteiro.isEmpty() ? new AiResposta("(fim do roteiro)", List.of()) : roteiro.poll();
            }

            @Override
            public void responderFerramentas(List<AiResultadoFerramenta> resultados) {
                resultadosRecebidos.add(resultados);
            }
        };
    }
}
