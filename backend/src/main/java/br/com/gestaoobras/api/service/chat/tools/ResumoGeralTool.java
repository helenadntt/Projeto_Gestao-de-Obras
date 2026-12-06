package br.com.gestaoobras.api.service.chat.tools;

import br.com.gestaoobras.api.dto.dashboard.DashboardResumoResponseDTO;
import br.com.gestaoobras.api.security.UsuarioAutenticado;
import br.com.gestaoobras.api.service.DashboardService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;

@Component
@RequiredArgsConstructor
class ResumoGeralTool implements FerramentaConsulta {

    private final DashboardService dashboardService;

    @Override
    public String nome() {
        return "resumo_geral";
    }

    @Override
    public String descricao() {
        return "Indicadores consolidados de todas as obras: quantidade por status, progresso médio, orçamento, "
                + "receitas/despesas pagas e pendentes, saldos, fluxo mensal e alertas ativos.";
    }

    @Override
    public Map<String, Object> parametros() {
        return Esquema.objeto().build();
    }

    @Override
    public ResultadoConsulta executar(Argumentos args, UsuarioAutenticado usuario) {
        DashboardResumoResponseDTO r = dashboardService.obterResumoGeral();
        Map<String, Object> dados = new LinkedHashMap<>();
        dados.put("totalObras", r.totalObras());
        dados.put("obrasPorStatus", r.obrasPorStatus());
        dados.put("progressoMedioPercentual", r.progressoMedioObras());
        dados.put("orcamentoTotalPrevisto", Formatos.moeda(r.orcamentoTotalPrevisto()));
        dados.put("receitasPagas", Formatos.moeda(r.totalReceitasPagas()));
        dados.put("receitasPendentes", Formatos.moeda(r.totalReceitasPendentes()));
        dados.put("despesasPagas", Formatos.moeda(r.totalDespesasPagas()));
        dados.put("despesasPendentes", Formatos.moeda(r.totalDespesasPendentes()));
        dados.put("saldoRealizado", Formatos.moeda(r.saldoRealizadoGeral()));
        dados.put("saldoProjetado", Formatos.moeda(r.saldoProjetadoGeral()));
        dados.put("fluxoMensal", r.fluxoMensal());
        dados.put("alertas", r.alertasObras().stream().map(a -> Map.of(
                "obraId", a.obraId(), "obra", a.obraNome(), "severidade", a.severidade(), "tipos", a.tipos())).toList());
        return ResultadoConsulta.de(dados);
    }
}
