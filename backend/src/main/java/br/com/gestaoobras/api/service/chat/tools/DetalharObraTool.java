package br.com.gestaoobras.api.service.chat.tools;

import br.com.gestaoobras.api.dto.obra.ObraDetalheResponseDTO;
import br.com.gestaoobras.api.dto.obra.ObraResponseDTO;
import br.com.gestaoobras.api.dto.obra.ResumoFinanceiroObraDTO;
import br.com.gestaoobras.api.security.UsuarioAutenticado;
import br.com.gestaoobras.api.service.ObraService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;

@Component
@RequiredArgsConstructor
class DetalharObraTool implements FerramentaConsulta {

    private final ObraService obraService;
    private final ObraResolver obraResolver;

    @Override
    public String nome() {
        return "detalhar_obra";
    }

    @Override
    public String descricao() {
        return "Detalhes de uma obra: dados gerais, prazo, dias restantes, progresso e resumo financeiro "
                + "(receitas, despesas, saldos, orçamento utilizado e despesas por centro de custo).";
    }

    @Override
    public Map<String, Object> parametros() {
        return Esquema.objeto()
                .inteiro("obraId", "Id da obra (preferencial)", false)
                .texto("nomeObra", "Nome da obra, se o id não for conhecido", false)
                .build();
    }

    @Override
    public ResultadoConsulta executar(Argumentos args, UsuarioAutenticado usuario) {
        ObraResponseDTO alvo = obraResolver.resolver(args);
        ObraDetalheResponseDTO d = obraService.buscarDetalhesPorId(alvo.id());
        ObraResponseDTO o = d.obra();
        ResumoFinanceiroObraDTO f = d.resumoFinanceiro();
        Map<String, Object> dados = new LinkedHashMap<>();
        dados.put("id", o.id());
        dados.put("nome", o.nome());
        dados.put("cliente", o.cliente());
        dados.put("endereco", o.endereco());
        dados.put("responsavel", o.responsavel());
        dados.put("status", o.status());
        dados.put("progressoPercentual", o.progressoPercentual());
        dados.put("dataInicio", Formatos.data(o.dataInicio()));
        dados.put("previsaoFim", Formatos.data(o.previsaoFim()));
        dados.put("dataConclusao", Formatos.data(o.dataConclusao()));
        dados.put("diasRestantes", d.diasRestantes());
        dados.put("atrasada", o.atrasada());
        dados.put("orcamentoPrevisto", Formatos.moeda(f.orcamentoPrevisto()));
        dados.put("receitasPagas", Formatos.moeda(f.totalReceitasPagas()));
        dados.put("receitasPendentes", Formatos.moeda(f.totalReceitasPendentes()));
        dados.put("despesasPagas", Formatos.moeda(f.totalDespesasPagas()));
        dados.put("despesasPendentes", Formatos.moeda(f.totalDespesasPendentes()));
        dados.put("saldoRealizado", Formatos.moeda(f.saldoRealizado()));
        dados.put("saldoProjetado", Formatos.moeda(f.saldoProjetado()));
        dados.put("orcamentoDisponivel", Formatos.moeda(f.orcamentoDisponivel()));
        dados.put("percentualOrcamentoUtilizado", f.percentualOrcamentoUtilizado());
        dados.put("orcamentoExcedido", f.orcamentoExcedido());
        dados.put("quantidadeLancamentos", f.quantidadeLancamentos());
        dados.put("despesasPorCentroCusto", f.despesasPorCentroCusto().stream()
                .map(c -> Map.of("centroCusto", String.valueOf(c.centroCustoNome()), "total", Formatos.moeda(c.totalValor())))
                .toList());
        return ResultadoConsulta.de(dados);
    }
}
