package br.com.gestaoobras.api.service.chat.tools;

import br.com.gestaoobras.api.security.UsuarioAutenticado;
import br.com.gestaoobras.api.service.CentroCustoService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
@RequiredArgsConstructor
class ListarCentrosCustoTool implements FerramentaConsulta {

    private final CentroCustoService centroCustoService;

    @Override
    public String nome() {
        return "listar_centros_custo";
    }

    @Override
    public String descricao() {
        return "Lista os centros de custo ativos (id e nome) usados para classificar despesas.";
    }

    @Override
    public Map<String, Object> parametros() {
        return Esquema.objeto().build();
    }

    @Override
    public ResultadoConsulta executar(Argumentos args, UsuarioAutenticado usuario) {
        return ResultadoConsulta.de(Map.of("centrosCusto", centroCustoService.listar(true).stream()
                .map(c -> Map.of("id", c.id(), "nome", c.nome()))
                .toList()));
    }
}
