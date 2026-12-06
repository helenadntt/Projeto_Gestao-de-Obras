package br.com.gestaoobras.api.service.chat.tools;

import java.util.List;

/**
 * @param dados       conteúdo devolvido ao modelo (mapas/listas simples serializáveis)
 * @param acaoCliente ação opcional para a interface (ex.: navegar para uma página)
 * @param fontes      títulos da documentação usados, exibidos como referência ao usuário
 */
public record ResultadoConsulta(Object dados, AcaoCliente acaoCliente, List<String> fontes) {

    public static ResultadoConsulta de(Object dados) {
        return new ResultadoConsulta(dados, null, List.of());
    }

    public record AcaoCliente(String tipo, String rota, String rotulo) {}
}
