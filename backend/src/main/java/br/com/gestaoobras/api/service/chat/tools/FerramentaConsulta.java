package br.com.gestaoobras.api.service.chat.tools;

import br.com.gestaoobras.api.security.UsuarioAutenticado;

/** Ferramenta somente leitura (ou de navegação na interface): executa imediatamente. */
public non-sealed interface FerramentaConsulta extends FerramentaChat {

    ResultadoConsulta executar(Argumentos args, UsuarioAutenticado usuario);
}
