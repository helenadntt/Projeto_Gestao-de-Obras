package br.com.gestaoobras.api.service.chat.tools;

import br.com.gestaoobras.api.security.UsuarioAutenticado;

import java.util.Map;

/**
 * Ferramenta que o assistente pode chamar. Cada implementação é uma lista branca explícita:
 * a IA nunca acessa banco, SQL ou serviços que não estejam declarados aqui.
 */
public sealed interface FerramentaChat permits FerramentaConsulta, FerramentaAcao {

    String nome();

    String descricao();

    /** JSON Schema dos argumentos (subconjunto OpenAPI aceito pelos provedores). */
    Map<String, Object> parametros();

    /** Ferramentas administrativas nem são oferecidas ao modelo para usuários comuns. */
    default boolean somenteAdmin() {
        return false;
    }

    default boolean permitidaPara(UsuarioAutenticado usuario) {
        return !somenteAdmin() || usuario.isAdmin();
    }
}
