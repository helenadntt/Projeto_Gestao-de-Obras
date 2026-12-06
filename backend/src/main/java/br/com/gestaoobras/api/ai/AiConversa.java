package br.com.gestaoobras.api.ai;

import java.util.List;

/** Uma rodada de conversa com o modelo, incluindo o laço de chamadas de ferramenta. */
public interface AiConversa {

    /** Envia o estado atual ao modelo e devolve texto e/ou chamadas de ferramenta. */
    AiResposta gerar();

    /** Devolve ao modelo os resultados das ferramentas pedidas na última resposta. */
    void responderFerramentas(List<AiResultadoFerramenta> resultados);
}
