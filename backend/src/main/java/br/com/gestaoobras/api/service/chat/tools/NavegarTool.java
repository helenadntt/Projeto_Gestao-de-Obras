package br.com.gestaoobras.api.service.chat.tools;

import br.com.gestaoobras.api.security.UsuarioAutenticado;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/** Leva o usuário a uma página. Rotas são uma lista fechada: o modelo não consegue montar URLs arbitrárias. */
@Component
class NavegarTool implements FerramentaConsulta {

    private static final Map<String, String[]> DESTINOS = Map.of(
            "DASHBOARD", new String[]{"/", "Abrir Dashboard"},
            "OBRAS", new String[]{"/obras", "Abrir Obras"},
            "FINANCEIRO", new String[]{"/financeiro", "Abrir Financeiro"},
            "CENTROS_CUSTO", new String[]{"/centros-custo", "Abrir Centros de Custo"},
            "CONFIGURACOES", new String[]{"/configuracoes", "Abrir Configurações"});

    @Override
    public String nome() {
        return "navegar_para";
    }

    @Override
    public String descricao() {
        return "Mostra ao usuário um botão para abrir uma página do sistema. Para os detalhes de uma obra use "
                + "destino OBRA com obraId. Use quando o usuário pedir para ir a algum lugar ou quando ajudar a concluir a tarefa.";
    }

    @Override
    public Map<String, Object> parametros() {
        return Esquema.objeto()
                .enumeracao("destino", "Página de destino", true,
                        List.of("DASHBOARD", "OBRAS", "OBRA", "FINANCEIRO", "CENTROS_CUSTO", "CONFIGURACOES"))
                .inteiro("obraId", "Obrigatório quando destino = OBRA", false)
                .build();
    }

    @Override
    public ResultadoConsulta executar(Argumentos args, UsuarioAutenticado usuario) {
        String destino = args.textoObrigatorio("destino", 20).toUpperCase();
        ResultadoConsulta.AcaoCliente acao;
        if ("OBRA".equals(destino)) {
            Long obraId = args.id("obraId");
            if (obraId == null) {
                throw new FerramentaInvalidaException("Informe obraId para o destino OBRA.");
            }
            acao = new ResultadoConsulta.AcaoCliente("NAVEGAR", "/obras/" + obraId, "Abrir obra");
        } else {
            String[] d = DESTINOS.get(destino);
            if (d == null) {
                throw new FerramentaInvalidaException("Destino desconhecido: " + destino);
            }
            acao = new ResultadoConsulta.AcaoCliente("NAVEGAR", d[0], d[1]);
        }
        return new ResultadoConsulta(Map.of("botaoExibido", acao.rotulo()), acao, List.of());
    }
}
