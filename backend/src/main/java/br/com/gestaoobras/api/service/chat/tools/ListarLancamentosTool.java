package br.com.gestaoobras.api.service.chat.tools;

import br.com.gestaoobras.api.domain.enums.StatusPagamento;
import br.com.gestaoobras.api.domain.enums.TipoLancamento;
import br.com.gestaoobras.api.dto.lancamento.LancamentoResponseDTO;
import br.com.gestaoobras.api.security.UsuarioAutenticado;
import br.com.gestaoobras.api.service.LancamentoFinanceiroService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;

@Component
@RequiredArgsConstructor
class ListarLancamentosTool implements FerramentaConsulta {

    private final LancamentoFinanceiroService lancamentoService;

    @Override
    public String nome() {
        return "listar_lancamentos";
    }

    @Override
    public String descricao() {
        return "Lista lançamentos financeiros mais recentes (id, obra, descrição, tipo, valor, datas, status), "
                + "com filtros opcionais por obra, tipo, status de pagamento e período de competência.";
    }

    @Override
    public Map<String, Object> parametros() {
        return Esquema.objeto()
                .inteiro("obraId", "Filtrar por obra", false)
                .enumeracao("tipo", "RECEITA ou DESPESA", false, TipoLancamento.values())
                .enumeracao("statusPagamento", "PENDENTE, PAGO ou CANCELADO", false, StatusPagamento.values())
                .texto("dataInicio", "Competência inicial AAAA-MM-DD", false)
                .texto("dataFim", "Competência final AAAA-MM-DD", false)
                .inteiro("limite", "Máximo de itens (1 a 20, padrão 10)", false)
                .build();
    }

    @Override
    public ResultadoConsulta executar(Argumentos args, UsuarioAutenticado usuario) {
        Integer limite = args.inteiro("limite", 1, 20);
        Page<LancamentoResponseDTO> pagina = lancamentoService.listar(
                args.id("obraId"), null,
                args.enumeracao("tipo", TipoLancamento.class),
                args.enumeracao("statusPagamento", StatusPagamento.class),
                args.data("dataInicio"), args.data("dataFim"),
                PageRequest.of(0, limite != null ? limite : 10, Sort.by(Sort.Direction.DESC, "dataCompetencia", "id")));
        Map<String, Object> dados = new LinkedHashMap<>();
        dados.put("total", pagina.getTotalElements());
        dados.put("lancamentos", pagina.getContent().stream().map(l -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", l.id());
            m.put("obra", l.obraNome());
            m.put("obraId", l.obraId());
            m.put("descricao", l.descricao());
            m.put("tipo", l.tipo());
            m.put("valor", Formatos.moeda(l.valor()));
            m.put("competencia", Formatos.data(l.dataCompetencia()));
            m.put("pagamento", Formatos.data(l.dataPagamento()));
            m.put("status", l.statusPagamento());
            m.put("centroCusto", l.centroCustoNome());
            return m;
        }).toList());
        return ResultadoConsulta.de(dados);
    }
}
