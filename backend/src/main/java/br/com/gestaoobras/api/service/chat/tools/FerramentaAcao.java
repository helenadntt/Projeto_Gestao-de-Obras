package br.com.gestaoobras.api.service.chat.tools;

import br.com.gestaoobras.api.security.UsuarioAutenticado;
import com.fasterxml.jackson.databind.JsonNode;

/**
 * Ferramenta que altera dados. Em duas fases:
 * {@link #preparar} valida tudo e gera o resumo exibido ao usuário (sem efeito colateral);
 * {@link #executar} roda apenas após confirmação explícita, com os argumentos congelados na preparação.
 */
public non-sealed interface FerramentaAcao extends FerramentaChat {

    AcaoPreparada preparar(Argumentos args, UsuarioAutenticado usuario);

    /** Devolve uma frase curta descrevendo o que foi feito, para o histórico e o modelo. */
    String executar(JsonNode argumentosCongelados, UsuarioAutenticado usuario);

    /**
     * @param argumentos argumentos normalizados e validados que serão usados na execução
     * @param resumo     texto gerado pelo servidor (não pela IA) descrevendo exatamente o efeito
     */
    record AcaoPreparada(String titulo, String resumo, JsonNode argumentos) {}
}
